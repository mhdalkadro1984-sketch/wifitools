package com.example.data.network

import com.example.data.model.DnsState
import com.example.data.model.PingEntry
import com.example.data.model.PingState
import com.example.data.model.PortCheckItem
import com.example.data.model.PortScanState
import com.example.data.model.WolState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

class NetworkDiagnostics {

    private val commonPorts: List<Pair<Int, String>> = listOf(
        21 to "FTP نقل ملفات",
        22 to "SSH تحكم آمن",
        23 to "Telnet",
        53 to "DNS نظام الأسماء",
        80 to "HTTP ويب/راوتر",
        443 to "HTTPS ويب آمن",
        445 to "SMB مشاركة ملفات",
        554 to "RTSP بث كاميرات",
        3389 to "RDP سطح مكتب بعيد",
        5000 to "UPnP / خدمات محلية",
        8080 to "HTTP بديل / لوحة تحكم",
        8443 to "HTTPS بديل",
        9100 to "طباعة شبكية"
    )

    fun runPing(rawHost: String, count: Int = 6): Flow<PingState> = flow {
        val host = rawHost.trim().removePrefix("http://").removePrefix("https://").substringBefore('/')
        if (host.isBlank()) {
            emit(PingState(host = rawHost, errorMessage = "يرجى إدخال عنوان IP أو نطاق صحيح."))
            return@flow
        }

        emit(PingState(isRunning = true, host = host))
        val targetAddr = runCatching { InetAddress.getByName(host) }.getOrNull()
        if (targetAddr == null) {
            emit(PingState(isRunning = false, host = host, errorMessage = "تعذر العثور على المضيف: $host"))
            return@flow
        }

        val entries = mutableListOf<PingEntry>()
        for (seq in 1..count) {
            val startNs = System.nanoTime()
            val reachable = runCatching { targetAddr.isReachable(1200) }.getOrDefault(false)
            val fallbackTcp = if (!reachable) {
                isPortOpen(targetAddr.hostAddress ?: host, 80, 700) ||
                    isPortOpen(targetAddr.hostAddress ?: host, 443, 700)
            } else {
                false
            }
            val elapsed = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
            val ok = reachable || fallbackTcp
            entries.add(
                PingEntry(
                    sequence = seq,
                    target = targetAddr.hostAddress ?: host,
                    success = ok,
                    latencyMs = if (ok) elapsed else null,
                    detail = when {
                        reachable -> "ICMP استجابة"
                        fallbackTcp -> "TCP استجابة"
                        else -> "انتهت المهلة"
                    }
                )
            )

            val okTimes = entries.mapNotNull { it.latencyMs }
            val loss = (((entries.size - okTimes.size) * 100) / entries.size)
            emit(
                PingState(
                    isRunning = seq < count,
                    host = host,
                    entries = entries.toList(),
                    minMs = okTimes.minOrNull(),
                    avgMs = if (okTimes.isNotEmpty()) okTimes.average().toInt() else null,
                    maxMs = okTimes.maxOrNull(),
                    packetLossPercent = loss
                )
            )
            if (seq < count) delay(320L)
        }
    }.flowOn(Dispatchers.IO)

    suspend fun scanCommonPorts(rawHost: String): PortScanState = withContext(Dispatchers.IO) {
        val host = rawHost.trim().removePrefix("http://").removePrefix("https://").substringBefore('/')
        if (host.isBlank()) {
            return@withContext PortScanState(errorMessage = "يرجى إدخال عنوان IP أو نطاق لفحص المنافذ.")
        }
        val ip = runCatching { InetAddress.getByName(host).hostAddress }.getOrNull()
            ?: return@withContext PortScanState(targetHost = host, errorMessage = "تعذر الوصول إلى العنوان: $host")

        val results = coroutineScope {
            commonPorts.map { (port, label) ->
                async(Dispatchers.IO) {
                    val startNs = System.nanoTime()
                    val open = isPortOpen(ip, port, 420)
                    val ms = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                    PortCheckItem(port = port, serviceAr = label, isOpen = open, latencyMs = if (open) ms else null)
                }
            }.awaitAll()
        }
        PortScanState(
            isRunning = false,
            targetHost = ip,
            results = results.sortedWith(compareByDescending<PortCheckItem> { it.isOpen }.thenBy { it.port })
        )
    }

    suspend fun lookupDns(rawDomain: String): DnsState = withContext(Dispatchers.IO) {
        val domain = rawDomain.trim().removePrefix("http://").removePrefix("https://").substringBefore('/')
        if (domain.isBlank()) {
            return@withContext DnsState(domain = rawDomain, errorMessage = "يرجى إدخال اسم نطاق مثل google.com.")
        }
        val startNs = System.nanoTime()
        runCatching {
            val all = InetAddress.getAllByName(domain).mapNotNull { it.hostAddress }.distinct()
            val ms = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
            DnsState(isRunning = false, domain = domain, addresses = all, elapsedMs = ms)
        }.getOrElse {
            DnsState(isRunning = false, domain = domain, errorMessage = "تعذر تحليل النطاق: $domain")
        }
    }

    suspend fun sendWakeOnLan(macRaw: String, broadcastIp: String = "255.255.255.255"): WolState =
        withContext(Dispatchers.IO) {
            val clean = macRaw.trim().replace(":", "").replace("-", "").replace(".", "")
            if (clean.length != 12 || !clean.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
                return@withContext WolState(
                    statusMessage = "صيغة عنوان MAC غير صحيحة. مثال: AA:BB:CC:DD:EE:FF",
                    isError = true
                )
            }
            runCatching {
                val macBytes = ByteArray(6) { i ->
                    clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                }
                val payload = ByteArray(6 + 16 * 6)
                for (i in 0 until 6) payload[i] = 0xFF.toByte()
                for (i in 6 until payload.size step 6) {
                    System.arraycopy(macBytes, 0, payload, i, 6)
                }
                val addr = InetAddress.getByName(broadcastIp.ifBlank { "255.255.255.255" })
                DatagramSocket().use { socket ->
                    socket.broadcast = true
                    socket.send(DatagramPacket(payload, payload.size, addr, 9))
                }
                WolState(
                    statusMessage = "تم إرسال حزمة الإيقاظ (Magic Packet) بنجاح إلى ${macRaw.uppercase()}",
                    isError = false
                )
            }.getOrElse { e ->
                WolState(
                    statusMessage = "فشل الإرسال: ${e.localizedMessage ?: "تأكد من الاتصال بالشبكة المحلية"}",
                    isError = true
                )
            }
        }

    private fun isPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        }.getOrDefault(false)
    }
}
