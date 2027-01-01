package com.example.data.router

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

data class RouterProbeResult(
    val isProbing: Boolean = false,
    val checkedIp: String? = null,
    val isReachable: Boolean = false,
    val recommendedUrl: String? = null,
    val supportsHttp: Boolean = false,
    val supportsHttps: Boolean = false,
    val openAdminPorts: List<Int> = emptyList(),
    val detectedBrandId: String? = null,
    val pageTitle: String? = null,
    val authRealm: String? = null,
    val requiresBasicAuth: Boolean = false,
    val statusNoteAr: String? = null
)

object RouterProber {
    private val adminPorts = listOf(80, 443, 8080, 8443, 8888)

    suspend fun probeRouter(targetIp: String): RouterProbeResult = withContext(Dispatchers.IO) {
        val cleanHost = targetIp.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore('/')
            .substringBefore(':')

        if (cleanHost.isBlank()) {
            return@withContext RouterProbeResult(
                isProbing = false,
                isReachable = false,
                statusNoteAr = "عنوان الراوتر غير صالح."
            )
        }

        val openPorts = adminPorts.filter { port -> isPortOpen(cleanHost, port, 420) }
        val supportsHttp = 80 in openPorts || 8080 in openPorts
        val supportsHttps = 443 in openPorts || 8443 in openPorts

        if (openPorts.isEmpty()) {
            return@withContext RouterProbeResult(
                isProbing = false,
                checkedIp = cleanHost,
                isReachable = false,
                openAdminPorts = emptyList(),
                recommendedUrl = "http://$cleanHost",
                statusNoteAr = "لم يستجب $cleanHost على منافذ الإدارة الشائعة. تأكد من اتصالك بنفس شبكة الراوتر أو جرّب عنواناً بديلاً."
            )
        }

        val preferredUrl = when {
            80 in openPorts -> "http://$cleanHost"
            443 in openPorts -> "https://$cleanHost"
            8080 in openPorts -> "http://$cleanHost:8080"
            8443 in openPorts -> "https://$cleanHost:8443"
            else -> "http://$cleanHost:${openPorts.first()}"
        }

        var pageTitle: String? = null
        var serverHeader: String? = null
        var authRealm: String? = null
        var requiresBasicAuth = false
        var finalUrl = preferredUrl

        // Safely inspect HTTP headers and initial HTML snippet (no TLS bypass)
        if (preferredUrl.startsWith("http://")) {
            runCatching {
                val conn = (URL(preferredUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 1500
                    readTimeout = 1800
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) NetToolsMK")
                }
                val code = conn.responseCode
                finalUrl = conn.url?.toString() ?: preferredUrl
                serverHeader = conn.getHeaderField("Server")
                val wwwAuth = conn.getHeaderField("WWW-Authenticate")
                if (code == HttpURLConnection.HTTP_UNAUTHORIZED || !wwwAuth.isNullOrBlank()) {
                    requiresBasicAuth = true
                    authRealm = extractRealm(wwwAuth)
                }

                val stream = if (code in 200..399) conn.inputStream else conn.errorStream
                if (stream != null) {
                    val snippet = BufferedReader(InputStreamReader(stream)).use { reader ->
                        val buf = CharArray(8192)
                        val count = reader.read(buf)
                        if (count > 0) String(buf, 0, count) else ""
                    }
                    pageTitle = extractTitle(snippet)
                    if (serverHeader == null) serverHeader = ""
                    val combinedFingerprint = "$pageTitle $serverHeader $authRealm $snippet".lowercase()
                    val matched = detectBrandId(combinedFingerprint)
                    conn.disconnect()
                    return@withContext RouterProbeResult(
                        isProbing = false,
                        checkedIp = cleanHost,
                        isReachable = true,
                        recommendedUrl = finalUrl,
                        supportsHttp = supportsHttp,
                        supportsHttps = supportsHttps,
                        openAdminPorts = openPorts,
                        detectedBrandId = matched,
                        pageTitle = pageTitle,
                        authRealm = authRealm,
                        requiresBasicAuth = requiresBasicAuth,
                        statusNoteAr = buildStatusNote(cleanHost, openPorts, requiresBasicAuth, matched)
                    )
                }
                conn.disconnect()
            }
        }

        val fallbackBrand = detectBrandId("$pageTitle $serverHeader $authRealm".lowercase())
        RouterProbeResult(
            isProbing = false,
            checkedIp = cleanHost,
            isReachable = true,
            recommendedUrl = finalUrl,
            supportsHttp = supportsHttp,
            supportsHttps = supportsHttps,
            openAdminPorts = openPorts,
            detectedBrandId = fallbackBrand,
            pageTitle = pageTitle,
            authRealm = authRealm,
            requiresBasicAuth = requiresBasicAuth,
            statusNoteAr = buildStatusNote(cleanHost, openPorts, requiresBasicAuth, fallbackBrand)
        )
    }

    private fun buildStatusNote(
        ip: String,
        ports: List<Int>,
        basicAuth: Boolean,
        brandId: String?
    ): String {
        val brandName = brandId?.let { RouterCatalog.findById(it)?.nameAr }
        val parts = mutableListOf<String>()
        parts.add("تم الاتصال بـ $ip عبر المنفذ ${ports.joinToString("/")}")
        if (brandName != null) parts.add("النوع المتوقع: $brandName")
        if (basicAuth) parts.add("يتطلب نافذة تسجيل دخول سريعة")
        return parts.joinToString(" • ")
    }

    private fun isPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        }.getOrDefault(false)
    }

    private fun extractTitle(html: String): String? {
        val match = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)
        return match?.groupValues?.getOrNull(1)
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.take(80)
    }

    private fun extractRealm(wwwAuth: String?): String? {
        if (wwwAuth.isNullOrBlank()) return null
        val match = Regex("realm=\"?([^\"]+)\"?", RegexOption.IGNORE_CASE).find(wwwAuth)
        return match?.groupValues?.getOrNull(1)?.trim()
    }

    fun detectBrandId(fingerprint: String): String? {
        return when {
            fingerprint.contains("moto-link") || fingerprint.contains("ml001") || fingerprint.contains("triple smart wireless") -> "moto-link"
            fingerprint.contains("tp-link") || fingerprint.contains("tplink") || fingerprint.contains("archer") || fingerprint.contains("td-w") || fingerprint.contains("tl-wr") -> "tplink"
            fingerprint.contains("mercusys") || fingerprint.contains("mwlogin") -> "mercusys"
            fingerprint.contains("huawei") || fingerprint.contains("hg8245") || fingerprint.contains("hg8145") || fingerprint.contains("hg630") || fingerprint.contains("hilink") || fingerprint.contains("b311") || fingerprint.contains("b535") -> "huawei"
            fingerprint.contains("zxhn") || fingerprint.contains("zte") -> "zte"
            fingerprint.contains("tenda") -> "tenda"
            fingerprint.contains("d-link") || fingerprint.contains("dlink") || fingerprint.contains("dir-") || fingerprint.contains("dsl-") -> "dlink"
            fingerprint.contains("xiaomi") || fingerprint.contains("miwifi") || fingerprint.contains("redmi router") -> "xiaomi"
            fingerprint.contains("netgear") || fingerprint.contains("nighthawk") || fingerprint.contains("orbi") -> "netgear"
            fingerprint.contains("asuswrt") || fingerprint.contains("asus") || fingerprint.contains("rt-ax") -> "asus"
            fingerprint.contains("mikrotik") || fingerprint.contains("routeros") || fingerprint.contains("webfig") -> "mikrotik"
            fingerprint.contains("linksys") || fingerprint.contains("velop") -> "linksys"
            fingerprint.contains("fiberhome") || fingerprint.contains("hg6143") -> "fiberhome"
            fingerprint.contains("cudy") -> "cudy"
            fingerprint.contains("totolink") -> "totolink"
            fingerprint.contains("nokia") || fingerprint.contains("alcatel") -> "nokia"
            fingerprint.contains("ubiquiti") || fingerprint.contains("unifi") || fingerprint.contains("airmax") || fingerprint.contains("edgeos") -> "ubiquiti"
            else -> null
        }
    }
}
