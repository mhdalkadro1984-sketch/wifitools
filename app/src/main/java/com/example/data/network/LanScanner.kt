package com.example.data.network

import com.example.data.model.DeviceCategory
import com.example.data.model.DeviceScanState
import com.example.data.model.DiscoveredDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger

class LanScanner {
    private val probePorts = listOf(80, 443, 53, 22, 445, 554, 8080, 62078, 9100, 5000)

    /**
     * Scans the connected IPv4 subnet, not an assumed /24.
     * Very large networks are rejected rather than unexpectedly probing tens of thousands of hosts.
     */
    fun scanSubnet(
        localIp: String?,
        gatewayIp: String?,
        aliases: Map<String, String> = emptyMap(),
        subnetMask: String? = null
    ): Flow<DeviceScanState> = channelFlow {
        val local = localIp?.let(::ipv4ToLong)
        val mask = subnetMask?.let(::ipv4ToLong)
        if (local == null || mask == null || !isContiguousMask(mask)) {
            send(DeviceScanState(isScanning = false, errorMessage = "تعذّر قراءة عنوان IP المحلي أو قناع الشبكة الحقيقي. تحقق من اتصال الهاتف بالشبكة ثم أعد المحاولة."))
            return@channelFlow
        }

        val prefixLength = java.lang.Long.bitCount(mask)
        if (prefixLength !in 22..30) {
            send(DeviceScanState(isScanning = false, errorMessage = "نطاق الشبكة /$prefixLength خارج الحدود المدعومة حالياً (من /22 إلى /30)."))
            return@channelFlow
        }

        val network = local and mask
        val broadcast = network or (0xFFFF_FFFFL xor mask)
        if (local <= network || local >= broadcast) {
            send(DeviceScanState(isScanning = false, errorMessage = "عنوان الهاتف ليس عنوان مضيف صالحاً ضمن قناع الشبكة المحدد."))
            return@channelFlow
        }
        val hostCount = (broadcast - network - 1L).toInt()
        if (hostCount !in 1..1022) {
            send(DeviceScanState(isScanning = false, errorMessage = "عدد عناوين الشبكة كبير جداً للفحص ضمن حدود الأداء الآمن."))
            return@channelFlow
        }

        val gateway = gatewayIp?.let(::ipv4ToLong)?.let(::longToIpv4)
        val localAddress = longToIpv4(local)
        val targets = (network + 1L until broadcast).map(::longToIpv4)
        val prefixLabel = "${longToIpv4(network)}/$prefixLength"
        val scanned = AtomicInteger(0)
        val found = mutableListOf<DiscoveredDevice>()
        val foundLock = Any()
        val semaphore = Semaphore(28)
        val resultChannel = Channel<DiscoveredDevice?>(Channel.UNLIMITED)

        send(DeviceScanState(isScanning = true, scannedCount = 0, totalCount = hostCount,
            subnetPrefix = prefixLabel, devices = emptyList()))

        coroutineScope {
            val consumerJob = launch {
                for (device in resultChannel) {
                    val count = scanned.incrementAndGet()
                    if (device != null) {
                        synchronized(foundLock) {
                            found.removeAll { it.ip == device.ip }
                            found.add(device)
                            found.sortWith(compareByDescending<DiscoveredDevice> { it.isGateway }
                                .thenByDescending { it.isSelf }
                                .thenBy { it.ip.substringAfterLast('.').toIntOrNull() ?: 999 })
                        }
                    }
                    if (count % 4 == 0 || device != null || count == hostCount) {
                        val snapshot = synchronized(foundLock) { found.toList() }
                        send(DeviceScanState(isScanning = count < hostCount, scannedCount = count,
                            totalCount = hostCount, subnetPrefix = prefixLabel, devices = snapshot,
                            lastScanTimeMillis = if (count == hostCount) System.currentTimeMillis() else null))
                    }
                }
            }

            val jobs = targets.map { ip ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        resultChannel.send(probeHost(ip, ip == gateway, ip == localAddress, aliases[ip]))
                    }
                }
            }
            jobs.awaitAll()
            resultChannel.close()
            consumerJob.join()
        }

        // Best-effort only: Android may hide or omit neighbor-cache entries on newer releases.
        val arpByIp = readArpTable()
        val foundByIp = synchronized(foundLock) {
            found.associateBy { it.ip }.toMutableMap()
        }
        // ARP can reveal a live neighbor even when ICMP and common TCP ports are filtered.
        val targetSet = targets.toHashSet()
        arpByIp.forEach { (ip, mac) ->
            if (ip in targetSet && ip !in foundByIp) {
                foundByIp[ip] = DiscoveredDevice(
                    ip = ip,
                    hostname = ip,
                    latencyMs = 0,
                    macAddress = mac,
                    category = DeviceCategory.UNKNOWN
                )
            }
        }
        val enriched = foundByIp.values.map { device ->
            device.copy(macAddress = device.macAddress ?: arpByIp[device.ip])
        }.sortedWith(
            compareByDescending<DiscoveredDevice> { it.isGateway }
                .thenByDescending { it.isSelf }
                .thenBy { it.ip.substringAfterLast('.').toIntOrNull() ?: 999 }
        )
        send(DeviceScanState(
            isScanning = false,
            scannedCount = hostCount,
            totalCount = hostCount,
            subnetPrefix = prefixLabel,
            devices = enriched,
            lastScanTimeMillis = System.currentTimeMillis()
        ))
    }.flowOn(Dispatchers.IO)

    private fun probeHost(ip: String, isGateway: Boolean, isSelf: Boolean, alias: String?): DiscoveredDevice? {
        if (isSelf) return DiscoveredDevice(
            ip = ip, hostname = runCatching { InetAddress.getByName(ip).hostName }.getOrDefault(ip),
            customAlias = alias, latencyMs = 0, openPorts = emptyList(),
            category = DeviceCategory.SELF, isGateway = false, isSelf = true
        )

        val startNs = System.nanoTime()
        val reachableByIcmp = runCatching { InetAddress.getByName(ip).isReachable(280) }.getOrDefault(false)
        val openPorts = mutableListOf<Int>()
        val portsToCheck = if (isGateway || reachableByIcmp) probePorts else listOf(80, 443, 62078, 53, 8080)
        for (port in portsToCheck) {
            if (isTcpPortOpen(ip, port, if (isGateway) 260 else 160)) {
                openPorts.add(port)
                if (!reachableByIcmp && !isGateway && openPorts.size >= 2) break
            }
        }
        if (!isGateway && !reachableByIcmp && openPorts.isEmpty()) return null

        val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
        val hostname = runCatching {
            val addr = InetAddress.getByName(ip)
            addr.canonicalHostName.takeIf { it.isNotBlank() } ?: ip
        }.getOrDefault(ip)
        return DiscoveredDevice(ip = ip, hostname = hostname, customAlias = alias,
            latencyMs = latencyMs, openPorts = openPorts.sorted(),
            category = inferCategory(isGateway, openPorts, hostname),
            isGateway = isGateway, isSelf = false)
    }

    private fun readArpTable(): Map<String, String> = runCatching {
        java.io.File("/proc/net/arp").useLines { lines ->
            parseArpTable(lines)
        }
    }.getOrDefault(emptyMap())

    private fun isTcpPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean = runCatching {
        Socket().use { it.connect(InetSocketAddress(ip, port), timeoutMs); true }
    }.getOrDefault(false)

    private fun inferCategory(isGateway: Boolean, openPorts: List<Int>, hostname: String): DeviceCategory {
        if (isGateway) return DeviceCategory.ROUTER
        val h = hostname.lowercase()
        return when {
            62078 in openPorts || h.contains("iphone") || h.contains("ipad") || h.contains("android") || h.contains("galaxy") || h.contains("redmi") -> DeviceCategory.PHONE
            9100 in openPorts || h.contains("printer") || h.contains("epson") || h.contains("hp-") || h.contains("canon") -> DeviceCategory.PRINTER
            554 in openPorts || h.contains("cam") || h.contains("nvr") || h.contains("dvr") || h.contains("iot") || h.contains("esp") -> DeviceCategory.CAMERA_IOT
            h.contains("tv") || h.contains("roku") || h.contains("appletv") || h.contains("chromecast") || h.contains("lgwebos") -> DeviceCategory.TV_MEDIA
            445 in openPorts || 22 in openPorts || h.contains("desktop") || h.contains("laptop") || h.contains("macbook") || h.contains("pc") -> DeviceCategory.COMPUTER
            else -> DeviceCategory.UNKNOWN
        }
    }

    internal companion object {
        internal fun parseArpTable(lines: Sequence<String>): Map<String, String> {
            val macPattern = Regex("(?i)^(?:[0-9a-f]{2}:){5}[0-9a-f]{2}$")
            return lines.drop(1).mapNotNull { line ->
                val columns = line.trim().split(Regex("\\s+"))
                if (columns.size < 4 || columns[2] == "0x0") return@mapNotNull null
                val ip = columns[0]
                val mac = columns[3].lowercase()
                if (ipv4ToLong(ip) == null || !macPattern.matches(mac) || mac == "00:00:00:00:00:00") {
                    null
                } else ip to mac
            }.toMap()
        }

        internal fun ipv4ToLong(value: String): Long? {
            val parts = value.split('.')
            if (parts.size != 4) return null
            var result = 0L
            for (part in parts) {
                val octet = part.toIntOrNull()?.takeIf { it in 0..255 } ?: return null
                result = (result shl 8) or octet.toLong()
            }
            return result
        }

        internal fun longToIpv4(value: Long): String =
            listOf(24, 16, 8, 0).joinToString(".") { ((value ushr it) and 0xFF).toString() }

        internal fun isContiguousMask(mask: Long): Boolean {
            val inverse = 0xFFFF_FFFFL xor mask
            return (inverse and (inverse + 1L)) == 0L
        }
    }
}
