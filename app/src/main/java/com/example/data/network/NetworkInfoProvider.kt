package com.example.data.network

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.telephony.TelephonyManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.model.ConnectionKind
import com.example.data.model.NetworkSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.Inet4Address
import kotlin.math.roundToInt

class NetworkInfoProvider(
    private val context: Context,
    private val okHttpClient: OkHttpClient
) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @Suppress("DEPRECATION")
    fun readSnapshot(existingPublicIp: String? = null, existingIsp: String? = null): NetworkSnapshot {
        val activeNetwork = connectivityManager.activeNetwork
        val capabilities = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        val linkProperties = activeNetwork?.let { connectivityManager.getLinkProperties(it) }
        val hasPerm = hasLocationPermission()

        if (activeNetwork == null || capabilities == null) {
            return NetworkSnapshot(
                isConnected = false,
                connectionKind = ConnectionKind.OFFLINE,
                locationPermissionGranted = hasPerm
            )
        }

        val isConnected = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val kind = when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectionKind.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ConnectionKind.CELLULAR
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ConnectionKind.ETHERNET
            else -> ConnectionKind.OFFLINE
        }

        val ipv4Link = linkProperties?.linkAddresses?.firstOrNull { it.address is Inet4Address }
        val localIp = ipv4Link?.address?.hostAddress
        val subnetMask = ipv4Link?.prefixLength?.let { prefixLengthToMask(it) }

        val gatewayFromRoute = linkProperties?.routes
            ?.firstOrNull { route ->
                val gateway = route.gateway
                route.isDefaultRoute &&
                    gateway is Inet4Address &&
                    !gateway.isAnyLocalAddress &&
                    !gateway.isLoopbackAddress &&
                    !gateway.isMulticastAddress
            }
            ?.gateway?.hostAddress

        val dnsServers = linkProperties?.dnsServers
            ?.mapNotNull { it.hostAddress }
            ?.distinct()
            ?: emptyList()

        var ssid: String? = null
        var bssid: String? = null
        var linkSpeedMbps: Int? = null
        var frequencyMhz: Int? = null
        var rssiDbm: Int? = null
        var wifiStandardLabel: String? = null
        var gatewayIp = gatewayFromRoute
        var ssidHidden = false

        if (kind == ConnectionKind.WIFI) {
            val wifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                (capabilities.transportInfo as? WifiInfo) ?: readLegacyWifiInfo()
            } else {
                readLegacyWifiInfo()
            }

            if (wifiInfo != null) {
                val rawSsid = wifiInfo.ssid?.trim('"')
                if (rawSsid.isNullOrBlank() || rawSsid.equals("<unknown ssid>", ignoreCase = true)) {
                    ssidHidden = !hasPerm
                    ssid = null
                } else {
                    ssid = rawSsid
                }

                val rawBssid = wifiInfo.bssid
                if (!rawBssid.isNullOrBlank() && rawBssid != "02:00:00:00:00:00") {
                    bssid = rawBssid
                }

                if (wifiInfo.linkSpeed > 0) {
                    linkSpeedMbps = wifiInfo.linkSpeed
                }
                if (wifiInfo.frequency > 0) {
                    frequencyMhz = wifiInfo.frequency
                }
                if (wifiInfo.rssi in -126..0) {
                    rssiDbm = wifiInfo.rssi
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    wifiStandardLabel = when (wifiInfo.wifiStandard) {
                        4 -> "Wi-Fi 4 (802.11n)"
                        5 -> "Wi-Fi 5 (802.11ac)"
                        6 -> "Wi-Fi 6 (802.11ax)"
                        8 -> "Wi-Fi 7 (802.11be)"
                        else -> null
                    }
                }
            }

            if (gatewayIp.isNullOrBlank() || gatewayIp == "0.0.0.0") {
                val dhcpGateway = runCatching { wifiManager.dhcpInfo?.gateway ?: 0 }.getOrDefault(0)
                gatewayIp = dhcpGateway
                    .takeIf { it != 0 }
                    ?.let(::intToIp)
                    ?.takeIf { it != "0.0.0.0" }
            }
        }

        val hasPhoneStatePermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        var cellularType: String? = null
        var cellularLevel: Int? = null
        if (kind == ConnectionKind.CELLULAR && hasPhoneStatePermission) {
            val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            if (telephony != null) {
                cellularType = runCatching { networkTypeLabel(telephony.dataNetworkType) }.getOrNull()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    cellularLevel = runCatching { telephony.signalStrength?.level?.coerceIn(0, 4) }.getOrNull()
                }
            }
        }
        val signalPercent = rssiDbm?.let(::rssiToPercent)
            ?: cellularLevel?.times(25)
            ?: 0

        return NetworkSnapshot(
            isConnected = isConnected,
            connectionKind = kind,
            ssid = ssid,
            bssid = bssid,
            localIp = localIp,
            gatewayIp = gatewayIp,
            subnetMask = subnetMask,
            dnsServers = dnsServers,
            linkSpeedMbps = linkSpeedMbps,
            frequencyMhz = frequencyMhz,
            rssiDbm = rssiDbm,
            signalPercent = signalPercent,
            wifiStandardLabel = wifiStandardLabel,
            cellularNetworkTypeLabel = cellularType,
            cellularSignalLevel = cellularLevel,
            publicIp = existingPublicIp,
            ispName = existingIsp,
            locationPermissionGranted = hasPerm,
            phoneStatePermissionGranted = hasPhoneStatePermission,
            isWifiSsidHiddenByPermission = ssidHidden
        )
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun readLegacyWifiInfo(): WifiInfo? {
        return runCatching { wifiManager.connectionInfo }.getOrNull()
    }

    suspend fun fetchPublicIpInfo(): Pair<String?, String?> = withContext(Dispatchers.IO) {
        // Primary: ipwho.is returns IP + ISP cleanly without API keys
        runCatching {
            val request = Request.Builder()
                .url("https://ipwho.is/")
                .header("Accept", "application/json")
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    if (json.optBoolean("success", false)) {
                        val ip = json.optString("ip").takeIf { it.isNotBlank() }
                        val conn = json.optJSONObject("connection")
                        val isp = conn?.optString("isp")?.takeIf { it.isNotBlank() }
                            ?: conn?.optString("org")?.takeIf { it.isNotBlank() }
                        return@withContext ip to isp
                    }
                }
            }
        }

        // Fallback: ipify
        runCatching {
            val request = Request.Builder()
                .url("https://api.ipify.org?format=json")
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val ip = JSONObject(body).optString("ip").takeIf { it.isNotBlank() }
                    return@withContext ip to null
                }
            }
        }

        null to null
    }

    private fun rssiToPercent(rssi: Int): Int {
        return when {
            rssi <= -100 -> 0
            rssi >= -45 -> 100
            else -> (((rssi + 100) / 55.0) * 100.0).roundToInt().coerceIn(0, 100)
        }
    }

    private fun networkTypeLabel(type: Int): String = when (type) {
        TelephonyManager.NETWORK_TYPE_GPRS, TelephonyManager.NETWORK_TYPE_GSM -> "2G"
        TelephonyManager.NETWORK_TYPE_EDGE, TelephonyManager.NETWORK_TYPE_CDMA,
        TelephonyManager.NETWORK_TYPE_1xRTT, TelephonyManager.NETWORK_TYPE_IDEN -> "2G"
        TelephonyManager.NETWORK_TYPE_UMTS, TelephonyManager.NETWORK_TYPE_EVDO_0,
        TelephonyManager.NETWORK_TYPE_EVDO_A, TelephonyManager.NETWORK_TYPE_HSDPA,
        TelephonyManager.NETWORK_TYPE_HSUPA, TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_EVDO_B, TelephonyManager.NETWORK_TYPE_EHRPD,
        TelephonyManager.NETWORK_TYPE_HSPAP, TelephonyManager.NETWORK_TYPE_TD_SCDMA -> "3G"
        TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
        TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
        TelephonyManager.NETWORK_TYPE_IWLAN -> "Wi-Fi Calling"
        else -> "غير معروف"
    }

    private fun prefixLengthToMask(prefixLength: Int): String? {
        if (prefixLength !in 0..32) return null
        val mask = if (prefixLength == 0) 0 else (-1 shl (32 - prefixLength))
        return listOf(
            (mask ushr 24) and 0xFF,
            (mask ushr 16) and 0xFF,
            (mask ushr 8) and 0xFF,
            mask and 0xFF
        ).joinToString(".")
    }

    private fun intToIp(ip: Int): String {
        return "${ip and 0xFF}.${(ip ushr 8) and 0xFF}.${(ip ushr 16) and 0xFF}.${(ip ushr 24) and 0xFF}"
    }

}
