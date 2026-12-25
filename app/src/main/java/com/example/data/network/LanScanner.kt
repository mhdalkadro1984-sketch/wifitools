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

    fun scanSubnet(
        localIp: String?,
        gatewayIp: String?,
        aliases: Map<String, String> = emptyMap()
    ): Flow<DeviceScanState> = channelFlow {
        val baseIp = localIp ?: gatewayIp
        if (baseIp.isNullOrBlank() || baseIp.count { it == '.' } != 3) {
            send(
                DeviceScanState(
                    isScanning = false,
                    errorMessage = "لا يوجد عنوان IP محلي. يرجى الاتصال بشبكة واي فاي أولاً."
                )
            )
            return@channelFlow
        }

        val prefix = baseIp.substringBeforeLast('.')
        val total = 254
        val scanned = AtomicInteger(0)
        val found = mutableListOf<DiscoveredDevice>()
        val foundLock = Any()
        val semaphore = Semaphore(28)
        val resultChannel = Channel<Pair<Int, DiscoveredDevice?>>(Channel.UNLIMITED)

        send(
            DeviceScanState(
                isScanning = true,
                scannedCount = 0,
                totalCount = total,
                subnetPrefix = "$prefix.0/24",
                devices = emptyList()
            )
        )

        coroutineScope {
            val consumerJob = launch {
                for ((_, device) in resultChannel) {
                    val count = scanned.incrementAndGet()
                    if (device != null) {
                        synchronized(foundLock) {
                            found.removeAll { it.ip == device.ip }
                            found.add(device)
                            found.sortWith(
                                compareByDescending<DiscoveredDevice> { it.isGateway }
                                    .thenByDescending { it.isSelf }
                                    .thenBy { it.ip.substringAfterLast('.').toIntOrNull() ?: 999 }
                            )
                        }
                    }
                    if (count % 4 == 0 || device != null || count == total) {
                        val snapshot = synchronized(foundLock) { found.toList() }
                        send(
                            DeviceScanState(
                                isScanning = count < total,
                                scannedCount = count,
                                totalCount = total,
                                subnetPrefix = "$prefix.0/24",
                                devices = snapshot,
                                lastScanTimeMillis = if (count == total) System.currentTimeMillis() else null
                            )
                        )
                    }
                }
            }

            val jobs = (1..total).map { host ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val ip = "$prefix.$host"
                        val device = probeHost(
                            ip = ip,
                            isGateway = ip == gatewayIp,
                            isSelf = ip == localIp,
                            alias = aliases[ip]
                        )
                        resultChannel.send(host to device)
                    }
                }
            }
            jobs.awaitAll()
            resultChannel.close()
            consumerJob.join()
        }
    }.flowOn(Dispatchers.IO)

    private fun probeHost(
        ip: String,
        isGateway: Boolean,
        isSelf: Boolean,
        alias: String?
    ): DiscoveredDevice? {
        if (isSelf) {
            return DiscoveredDevice(
                ip = ip,
                hostname = runCatching { InetAddress.getByName(ip).hostName }.getOrDefault(ip),
                customAlias = alias,
                latencyMs = 0,
                openPorts = emptyList(),
                category = DeviceCategory.SELF,
                isGateway = false,
                isSelf = true
            )
        }

        val startNs = System.nanoTime()
        val reachableByIcmp = runCatching {
            InetAddress.getByName(ip).isReachable(280)
        }.getOrDefault(false)

        val openPorts = mutableListOf<Int>()
        val portsToCheck = if (isGateway || reachableByIcmp) probePorts else listOf(80, 443, 62078, 53, 8080)
        for (port in portsToCheck) {
            if (isTcpPortOpen(ip, port, timeoutMs = if (isGateway) 260 else 160)) {
                openPorts.add(port)
                if (!reachableByIcmp && !isGateway && openPorts.size >= 2) break
            }
        }

        if (!isGateway && !reachableByIcmp && openPorts.isEmpty()) {
            return null
        }

        val latencyMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
        val hostname = runCatching {
            val addr = InetAddress.getByName(ip)
            addr.canonicalHostName.takeIf { it.isNotBlank() } ?: ip
        }.getOrDefault(ip)

        val category = inferCategory(isGateway, openPorts, hostname)
        return DiscoveredDevice(
            ip = ip,
            hostname = hostname,
            customAlias = alias,
            latencyMs = latencyMs,
            openPorts = openPorts.sorted(),
            category = category,
            isGateway = isGateway,
            isSelf = false
        )
    }

    private fun isTcpPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        }.getOrDefault(false)
    }

    private fun inferCategory(isGateway: Boolean, openPorts: List<Int>, hostname: String): DeviceCategory {
        if (isGateway) return DeviceCategory.ROUTER
        val h = hostname.lowercase()
        return when {
            62078 in openPorts || h.contains("iphone") || h.contains("ipad") || h.contains("android") || h.contains("galaxy") || h.contains("redmi") -> DeviceCategory.PHONE
            9100 in openPorts || h.contains("printer") || h.contains("epson") || h.contains("hp-") || h.contains("canon") -> DeviceCategory.PRINTER
            554 in openPorts || h.contains("cam") || h.contains("nvr") || h.contains("dvr") || h.contains("iot") || h.contains("esp") -> DeviceCategory.CAMERA_IOT
            h.contains("tv") || h.contains("roku") || h.contains("appletv") || h.contains("chromecast") || h.contains("lgwebos") -> DeviceCategory.TV_MEDIA
            445 in openPorts || 22 in openPorts || h.contains("desktop") || h.contains("laptop") || h.contains("macbook") || h.contains("pc") -> DeviceCategory.COMPUTER
            53 in openPorts || (80 in openPorts && 443 in openPorts) -> DeviceCategory.ROUTER
            else -> DeviceCategory.UNKNOWN
        }
    }
}
