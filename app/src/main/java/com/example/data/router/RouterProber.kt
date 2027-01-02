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

        if (!isPrivateRouterIpv4(cleanHost)) {
            return@withContext RouterProbeResult(
                isProbing = false,
                checkedIp = cleanHost.takeIf { it.isNotBlank() },
                isReachable = false,
                statusNoteAr = "لأمان الفحص، أدخل عنوان IPv4 محلياً خاصاً بالراوتر (مثل 192.168.1.1). لا يتم فحص عناوين الإنترنت العامة أو أسماء النطاقات."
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
                    // Never follow a router-controlled redirect to an external host.
                    // The initial probe is restricted to a private IPv4 address.
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) NetToolsMK")
                }
                try {
                    val code = conn.responseCode
                    finalUrl = conn.url?.toString() ?: preferredUrl
                    serverHeader = conn.getHeaderField("Server")
                    val wwwAuth = conn.getHeaderField("WWW-Authenticate")
                    if (code == HttpURLConnection.HTTP_UNAUTHORIZED || !wwwAuth.isNullOrBlank()) {
                        requiresBasicAuth = true
                        authRealm = extractRealm(wwwAuth)
                    }

                    // A 3xx response is not a router page. Redirects stay disabled,
                    // and their response bodies are deliberately not parsed.
                    val stream = when {
                        code in 200..299 -> conn.inputStream
                        code == HttpURLConnection.HTTP_UNAUTHORIZED || code >= 400 -> conn.errorStream
                        else -> null
                    }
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
                } finally {
                    conn.disconnect()
                }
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

    internal fun isPrivateRouterIpv4(host: String): Boolean {
        val octets = host.split('.').map { it.toIntOrNull() ?: return false }
        if (octets.size != 4 || octets.any { it !in 0..255 }) return false
        return when {
            octets[0] == 10 -> true
            octets[0] == 172 && octets[1] in 16..31 -> true
            octets[0] == 192 && octets[1] == 168 -> true
            octets[0] == 169 && octets[1] == 254 -> true
            else -> false
        }
    }

    fun detectBrandId(fingerprint: String): String? {
        val normalized = fingerprint.lowercase()
        return when {
            normalized.contains("moto-link") || normalized.contains("ml001") || normalized.contains("triple smart wireless") -> "moto-link"
            normalized.contains("tp-link") || normalized.contains("tplink") || normalized.contains("archer") || normalized.contains("td-w") || normalized.contains("tl-wr") -> "tplink"
            normalized.contains("mercusys") || normalized.contains("mwlogin") -> "mercusys"
            normalized.contains("huawei") || normalized.contains("hg8245") || normalized.contains("hg8145") || normalized.contains("hg630") || normalized.contains("hilink") || normalized.contains("b311") || normalized.contains("b535") -> "huawei"
            normalized.contains("zxhn") || normalized.contains("zte") -> "zte"
            normalized.contains("tenda") -> "tenda"
            normalized.contains("d-link") || normalized.contains("dlink") || normalized.contains("dir-") || normalized.contains("dsl-") -> "dlink"
            normalized.contains("xiaomi") || normalized.contains("miwifi") || normalized.contains("redmi router") -> "xiaomi"
            normalized.contains("netgear") || normalized.contains("nighthawk") || normalized.contains("orbi") -> "netgear"
            normalized.contains("asuswrt") || normalized.contains("asus") || normalized.contains("rt-ax") -> "asus"
            normalized.contains("mikrotik") || normalized.contains("routeros") || normalized.contains("webfig") -> "mikrotik"
            normalized.contains("linksys") || normalized.contains("velop") -> "linksys"
            normalized.contains("fiberhome") || normalized.contains("hg6143") -> "fiberhome"
            normalized.contains("cudy") -> "cudy"
            normalized.contains("totolink") -> "totolink"
            normalized.contains("nokia") || normalized.contains("alcatel") -> "nokia"
            normalized.contains("ubiquiti") || normalized.contains("unifi") || normalized.contains("airmax") || normalized.contains("edgeos") -> "ubiquiti"
            else -> null
        }
    }
}
