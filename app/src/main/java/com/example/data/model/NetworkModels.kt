package com.example.data.model

enum class ConnectionKind {
    WIFI,
    CELLULAR,
    ETHERNET,
    OFFLINE
}

data class NetworkSnapshot(
    val isConnected: Boolean = false,
    val connectionKind: ConnectionKind = ConnectionKind.OFFLINE,
    val ssid: String? = null,
    val bssid: String? = null,
    val localIp: String? = null,
    val gatewayIp: String? = null,
    val subnetMask: String? = null,
    val dnsServers: List<String> = emptyList(),
    val linkSpeedMbps: Int? = null,
    val frequencyMhz: Int? = null,
    val rssiDbm: Int? = null,
    val signalPercent: Int = 0,
    val wifiStandardLabel: String? = null,
    val cellularNetworkTypeLabel: String? = null,
    val cellularSignalLevel: Int? = null,
    val publicIp: String? = null,
    val ispName: String? = null,
    val locationPermissionGranted: Boolean = false,
    val phoneStatePermissionGranted: Boolean = false,
    val isWifiSsidHiddenByPermission: Boolean = false,
    val isRefreshingPublicIp: Boolean = false
) {
    val frequencyBandLabel: String?
        get() = when (frequencyMhz) {
            null -> null
            in 2400..2500 -> "2.4 GHz"
            in 4900..5900 -> "5 GHz"
            in 5925..7125 -> "6 GHz"
            else -> "$frequencyMhz MHz"
        }

    val channelEstimate: Int?
        get() = when (frequencyMhz) {
            null -> null
            2484 -> 14
            in 2412..2472 -> ((frequencyMhz - 2412) / 5) + 1
            in 5180..5825 -> ((frequencyMhz - 5000) / 5)
            else -> null
        }

    val signalQualityArabic: String
        get() = when {
            !isConnected -> "غير متصل"
            connectionKind != ConnectionKind.WIFI -> "متصل عبر الشبكة"
            signalPercent >= 80 -> "ممتازة"
            signalPercent >= 60 -> "جيدة جداً"
            signalPercent >= 40 -> "متوسطة"
            signalPercent > 0 -> "ضعيفة"
            else -> "غير محددة"
        }
}

enum class SpeedTestPhase {
    IDLE,
    PING,
    DOWNLOAD,
    UPLOAD,
    DONE,
    ERROR
}

data class SpeedTestState(
    val phase: SpeedTestPhase = SpeedTestPhase.IDLE,
    val progress: Float = 0f,
    val currentMbps: Double = 0.0,
    val downloadMbps: Double = 0.0,
    val uploadMbps: Double = 0.0,
    val pingMs: Double = 0.0,
    val jitterMs: Double = 0.0,
    val serverLabel: String = "Cloudflare Global",
    val samples: List<Float> = emptyList(),
    val errorMessage: String? = null
)

enum class DeviceCategory(val labelAr: String) {
    ROUTER("راوتر / بوابة"),
    PHONE("هاتف / لوحي"),
    COMPUTER("حاسوب"),
    TV_MEDIA("تلفاز / وسائط"),
    CAMERA_IOT("كاميرا / ذكي"),
    PRINTER("طابعة"),
    SELF("هذا الجهاز"),
    UNKNOWN("جهاز شبكة")
}

data class DiscoveredDevice(
    val ip: String,
    val hostname: String,
    val customAlias: String? = null,
    val latencyMs: Int,
    val openPorts: List<Int> = emptyList(),
    val macAddress: String? = null,
    val category: DeviceCategory = DeviceCategory.UNKNOWN,
    val isGateway: Boolean = false,
    val isSelf: Boolean = false
) {
    val displayName: String
        get() = customAlias?.takeIf { it.isNotBlank() }
            ?: when {
                isGateway -> "الراوتر الرئيسي"
                isSelf -> "هاتفي الحالي"
                hostname.isNotBlank() && hostname != ip -> hostname
                else -> "${category.labelAr} (${ip.substringAfterLast('.')})"
            }
}

data class DeviceScanState(
    val isScanning: Boolean = false,
    val scannedCount: Int = 0,
    val totalCount: Int = 254,
    val subnetPrefix: String? = null,
    val devices: List<DiscoveredDevice> = emptyList(),
    val lastScanTimeMillis: Long? = null,
    val errorMessage: String? = null
)

data class RouterGuideStep(
    val id: String,
    val titleAr: String,
    val summaryAr: String,
    val stepsAr: List<String>,
    val tipAr: String? = null
)

data class RouterBrand(
    val id: String,
    val name: String,
    val nameAr: String,
    val defaultIps: List<String>,
    val defaultUsernames: List<String>,
    val defaultPasswords: List<String>,
    val badgeColorHex: Long,
    val descriptionAr: String,
    val guides: List<RouterGuideStep>
)

data class PingEntry(
    val sequence: Int,
    val target: String,
    val success: Boolean,
    val latencyMs: Int? = null,
    val detail: String = ""
)

data class PingState(
    val isRunning: Boolean = false,
    val host: String = "1.1.1.1",
    val entries: List<PingEntry> = emptyList(),
    val minMs: Int? = null,
    val avgMs: Int? = null,
    val maxMs: Int? = null,
    val packetLossPercent: Int = 0,
    val errorMessage: String? = null
)

data class PortCheckItem(
    val port: Int,
    val serviceAr: String,
    val isOpen: Boolean,
    val latencyMs: Int? = null
)

data class PortScanState(
    val isRunning: Boolean = false,
    val targetHost: String = "",
    val results: List<PortCheckItem> = emptyList(),
    val errorMessage: String? = null
)

data class DnsState(
    val isRunning: Boolean = false,
    val domain: String = "google.com",
    val addresses: List<String> = emptyList(),
    val elapsedMs: Int? = null,
    val errorMessage: String? = null
)

data class WolState(
    val isSending: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

enum class AppThemeMode(val labelAr: String) {
    DARK("داكن"),
    LIGHT("فاتح"),
    SYSTEM("تلقائي")
}
