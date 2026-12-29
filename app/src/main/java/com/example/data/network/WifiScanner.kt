package com.example.data.network

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

data class NearbyWifiNetwork(
    val ssid: String,
    val bssid: String?,
    val rssi: Int,
    val frequencyMhz: Int,
    val capabilities: String
) {
    val band: String get() = when (frequencyMhz) {
        in 2400..2500 -> "2.4 GHz"
        in 4900..5900 -> "5 GHz"
        in 5925..7125 -> "6 GHz"
        else -> "$frequencyMhz MHz"
    }
    val channel: Int? get() = when (frequencyMhz) {
        2484 -> 14
        in 2412..2472 -> (frequencyMhz - 2412) / 5 + 1
        in 5000..5895 -> (frequencyMhz - 5000) / 5
        in 5955..7115 -> (frequencyMhz - 5950) / 5
        else -> null
    }
    val security: String get() = when {
        capabilities.contains("SAE", true) -> "WPA3"
        capabilities.contains("WPA2", true) -> "WPA2"
        capabilities.contains("WPA", true) -> "WPA"
        capabilities.contains("WEP", true) -> "WEP"
        capabilities.contains("EAP", true) -> "مؤسسية (EAP)"
        capabilities.contains("OWE", true) -> "Enhanced Open (OWE)"
        else -> "مفتوحة"
    }
    val suggestionSecurity: String? get() = when {
        ssid == "شبكة مخفية" -> null
        capabilities.contains("SAE", true) -> "WPA3"
        capabilities.contains("WPA2", true) && capabilities.contains("PSK", true) -> "WPA2"
        capabilities.contains("WPA", true) || capabilities.contains("WEP", true) ||
            capabilities.contains("EAP", true) || capabilities.contains("OWE", true) -> null
        else -> "OPEN"
    }
}

data class WifiScanSnapshot(
    val networks: List<NearbyWifiNetwork> = emptyList(),
    val scanAccepted: Boolean = false,
    val scannedAtMillis: Long = 0L,
    val message: String? = null
)

class WifiScanner(private val context: Context) {
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    fun hasScanPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    suspend fun scan(): WifiScanSnapshot {
        if (!hasScanPermission()) return WifiScanSnapshot(message = "يلزم منح إذن الموقع لفحص الشبكات القريبة.")
        if (!wifiManager.isWifiEnabled) return WifiScanSnapshot(message = "فعّل Wi-Fi أولاً.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
            if (!locationManager.isLocationEnabled) {
                return WifiScanSnapshot(message = "فعّل خدمات الموقع من إعدادات الهاتف للسماح لـ Android بإظهار نتائج مسح Wi-Fi.")
            }
        }

        val scanAction = WifiManager.SCAN_RESULTS_AVAILABLE_ACTION
        val completion = CompletableDeferred<Boolean>()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == scanAction && !completion.isCompleted) {
                    val updated = intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false)
                    completion.complete(updated)
                }
            }
        }
        var receiverRegistered = false
        var accepted = false
        var resultsUpdated: Boolean? = null
        try {
            val filter = IntentFilter(scanAction)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
            receiverRegistered = true
            accepted = runCatching { wifiManager.startScan() }.getOrDefault(false)
            if (accepted) {
                resultsUpdated = withTimeoutOrNull(12_000L) { completion.await() }
            }
        } catch (_: SecurityException) {
            return WifiScanSnapshot(message = "رفض Android طلب فحص الشبكات. راجع الأذونات الممنوحة.")
        } finally {
            if (receiverRegistered) runCatching { context.unregisterReceiver(receiver) }
        }

        val results = runCatching { wifiManager.scanResults }.getOrDefault(emptyList())
        val networks = results.mapNotNull { result ->
            val name = result.SSID?.takeIf { it.isNotBlank() && it != "<unknown ssid>" } ?: "شبكة مخفية"
            NearbyWifiNetwork(
                ssid = name,
                bssid = result.BSSID,
                rssi = result.level,
                frequencyMhz = result.frequency,
                capabilities = result.capabilities.orEmpty()
            )
        }.distinctBy { it.bssid ?: it.ssid }.sortedByDescending { it.rssi }
        val latestScanUs = results.maxOfOrNull { it.timestamp } ?: 0L
        val ageMs = if (latestScanUs > 0L) {
            (SystemClock.elapsedRealtimeNanos() / 1_000_000L - latestScanUs / 1_000L).coerceAtLeast(0L)
        } else null
        val actualScanTime = ageMs?.let { System.currentTimeMillis() - it } ?: 0L
        val message = when (resultsUpdated) {
            true -> "اكتمل الفحص وأبلغ Android عن تحديث النتائج."
            false -> "وصل إشعار الفحص لكن Android لم يحدّث النتائج؛ قد تكون المعروضة قديمة."
            null -> if (accepted) "لم يصل إشعار اكتمال الفحص خلال المهلة؛ النتائج المعروضة قد تكون مخزنة مؤقتاً."
                else "لم يقبل النظام بدء فحص جديد؛ النتائج المعروضة قد تكون مخزنة مؤقتاً."
        }
        return WifiScanSnapshot(
            networks = networks,
            scanAccepted = accepted,
            scannedAtMillis = actualScanTime,
            message = message
        )
    }

    fun suggestNetwork(ssid: String, password: String, security: String, isHidden: Boolean = true): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "إضافة الشبكات بهذه الطريقة تتطلب Android 10 أو أحدث."
        val cleanSsid = ssid.trim()
        if (cleanSsid.isEmpty()) return "أدخل اسم الشبكة."
        if (security !in setOf("OPEN", "WPA2", "WPA3")) {
            return "نوع الحماية غير مدعوم. لا يمكن إضافة WEP أو نوع غير معروف بأمان."
        }
        if (security != "OPEN" && password.length !in 8..63) {
            return "كلمة مرور WPA2/WPA3 يجب أن تتراوح بين 8 و63 حرفاً."
        }
        return try {
            val builder = WifiNetworkSuggestion.Builder().setSsid(cleanSsid).setIsHiddenSsid(isHidden)
            if (security == "WPA2") builder.setWpa2Passphrase(password)
            else if (security == "WPA3") builder.setWpa3Passphrase(password)
            val status = wifiManager.addNetworkSuggestions(listOf(builder.build()))
            when (status) {
                WifiManager.STATUS_NETWORK_SUGGESTIONS_SUCCESS ->
                    "أُرسلت الشبكة إلى النظام كاقتراح. قرار الاتصال النهائي للنظام وقد يتطلب موافقة المستخدم."
                WifiManager.STATUS_NETWORK_SUGGESTIONS_ERROR_ADD_DUPLICATE ->
                    "هذا الاقتراح موجود مسبقاً على الجهاز."
                else -> "رفض النظام إضافة الاقتراح (رمز الحالة: $status)."
            }
        } catch (securityException: SecurityException) {
            "لا توجد صلاحية كافية لإضافة اقتراح الشبكة."
        } catch (error: IllegalArgumentException) {
            "بيانات الشبكة غير صالحة."
        }
    }
}
