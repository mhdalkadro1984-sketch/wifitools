package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SignalWifiOff
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SpeedTestRecord
import com.example.data.model.ConnectionKind
import com.example.data.model.NetworkSnapshot
import com.example.ui.SignalMonitorState
import com.example.ui.components.BrandHeaderBar
import com.example.ui.components.GlassCard
import com.example.ui.components.TelemetryValueRow
import com.example.ui.components.ThroughputSparkChart
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale

@Composable
fun HomeScreen(
    snapshot: NetworkSnapshot,
    signalMonitor: SignalMonitorState,
    latestSpeed: SpeedTestRecord?,
    discoveredCount: Int,
    onRefresh: () -> Unit,
    onToggleSignalMonitor: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestPhoneStatePermission: () -> Unit,
    onCopyText: (label: String, value: String) -> Unit,
    onOpenSpeedTab: () -> Unit,
    onOpenDevicesTab: () -> Unit,
    onOpenRouterTab: () -> Unit,
    onOpenRouterWeb: (String) -> Unit,
    onOpenToolsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_network_hero_1798158086517)
    } else null

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BrandHeaderBar(
                    title = "أدوات الشبكة",
                    subtitle = "تصميم محمد القدرو",
                    trailing = {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        ) {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("home_refresh_button")
                            ) {
                                if (snapshot.isRefreshingPublicIp) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "تحديث بيانات الشبكة",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                )
            }

            // Hero Network Status Banner
            item {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.extraLarge)
                ) {
                    AsyncImage(
                        model = R.drawable.img_network_hero_1798158086517,
                        contentDescription = "خلفية حالة الشبكة",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(214.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(214.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xBB070C16),
                                        Color(0xE80A1120)
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val badgeColor = when {
                                    !snapshot.isConnected -> MaterialTheme.colorScheme.error
                                    snapshot.connectionKind == ConnectionKind.WIFI -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = badgeColor.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(badgeColor)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = when (snapshot.connectionKind) {
                                                ConnectionKind.WIFI -> "واي فاي متصل"
                                                ConnectionKind.CELLULAR -> "بيانات الهاتف"
                                                ConnectionKind.ETHERNET -> "إيثرنت متصل"
                                                ConnectionKind.OFFLINE -> "غير متصل"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                }

                                if (snapshot.frequencyBandLabel != null) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = snapshot.frequencyBandLabel.orEmpty(),
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF9BEFFF),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val statusIcon = when (snapshot.connectionKind) {
                                        ConnectionKind.WIFI -> Icons.Rounded.Wifi
                                        ConnectionKind.CELLULAR -> Icons.Rounded.CellTower
                                        ConnectionKind.ETHERNET -> Icons.Rounded.Router
                                        ConnectionKind.OFFLINE -> Icons.Rounded.SignalWifiOff
                                    }
                                    Icon(
                                        imageVector = statusIcon,
                                        contentDescription = null,
                                        tint = Color(0xFF00D4FF),
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = snapshot.ssid
                                            ?: when {
                                                snapshot.connectionKind == ConnectionKind.WIFI && snapshot.isWifiSsidHiddenByPermission ->
                                                    "شبكة واي فاي (مخفي الاسم)"
                                                snapshot.connectionKind == ConnectionKind.WIFI -> "شبكة واي فاي"
                                                snapshot.connectionKind == ConnectionKind.CELLULAR -> "اتصال البيانات الخلوية"
                                                snapshot.connectionKind == ConnectionKind.ETHERNET -> "شبكة سلكية"
                                                else -> "لا يوجد اتصال"
                                            },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    HeroMetricChip(
                                        label = "الإشارة",
                                        value = when {
                                            snapshot.rssiDbm != null -> "${snapshot.rssiDbm} dBm"
                                            snapshot.connectionKind == ConnectionKind.CELLULAR && snapshot.cellularSignalLevel != null ->
                                                "${snapshot.cellularSignalLevel}/4"
                                            else -> snapshot.signalQualityArabic
                                        }
                                    )
                                    HeroMetricChip(
                                        label = if (snapshot.connectionKind == ConnectionKind.CELLULAR) "تقنية الاتصال" else "سرعة الربط",
                                        value = if (snapshot.connectionKind == ConnectionKind.CELLULAR) {
                                            snapshot.cellularNetworkTypeLabel ?: "غير متاحة"
                                        } else {
                                            snapshot.linkSpeedMbps?.let { "$it Mbps" } ?: "—"
                                        }
                                    )
                                    HeroMetricChip(
                                        label = "القناة",
                                        value = snapshot.channelEstimate?.let { "CH $it" } ?: "—"
                                    )
                                }
                                if (snapshot.connectionKind == ConnectionKind.WIFI ||
                                    snapshot.connectionKind == ConnectionKind.CELLULAR && snapshot.cellularSignalLevel != null
                                ) {
                                    Spacer(Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { (snapshot.signalPercent / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape),
                                        color = if (snapshot.connectionKind == ConnectionKind.CELLULAR) Color(0xFF69B7FF) else Color(0xFF10E588),
                                        trackColor = Color.White.copy(alpha = 0.2f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Permission guidance for cellular signal information
            if (snapshot.connectionKind == ConnectionKind.CELLULAR && !snapshot.phoneStatePermissionGranted) {
                item {
                    GlassCard(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CellTower,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "عرض تقنية الشبكة وقوة إشارة الهاتف",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "يتطلب إذن الهاتف لقراءة نوع الاتصال ومستوى الإشارة فقط؛ لا يتيح هذا تحديد موقع البرج أو قياس المسافة إليه.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = onRequestPhoneStatePermission) {
                                Text("سماح")
                            }
                        }
                    }
                }
            }

            // Location permission banner if SSID is hidden
            if (snapshot.connectionKind == ConnectionKind.WIFI && !snapshot.locationPermissionGranted) {
                item {
                    GlassCard(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "إظهار اسم شبكة الواي فاي (SSID)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "يتطلب نظام أندرويد إذن الموقع لعرض اسم الشبكة وعنوان BSSID فقط.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = onRequestLocationPermission,
                                modifier = Modifier.testTag("request_location_btn"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text("السماح")
                            }
                        }
                    }
                }
            }

            // Live Network Signal Strength & Connection Strength Card
            item {
                val activePercent = if (signalMonitor.isMonitoring || signalMonitor.signalSamples.isNotEmpty()) {
                    signalMonitor.signalPercent
                } else {
                    snapshot.signalPercent
                }
                val activeRssi = if (signalMonitor.isMonitoring || signalMonitor.rssiDbm != null) {
                    signalMonitor.rssiDbm
                } else {
                    snapshot.rssiDbm
                }
                val signalColor = when {
                    activePercent >= 75 -> MaterialTheme.colorScheme.secondary
                    activePercent >= 45 -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.error
                }
                val connScore = if (signalMonitor.isMonitoring || signalMonitor.connectionScore > 0) {
                    signalMonitor.connectionScore
                } else if (snapshot.isConnected) {
                    (snapshot.signalPercent * 0.7 + 20).toInt().coerceIn(0, 100)
                } else 0
                val connGrade = if (signalMonitor.isMonitoring || signalMonitor.connectionGradeAr != "—") {
                    signalMonitor.connectionGradeAr
                } else {
                    snapshot.signalQualityArabic
                }

                GlassCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    borderColor = if (signalMonitor.isMonitoring) signalColor.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.SignalCellularAlt,
                                    contentDescription = null,
                                    tint = signalColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "قوة الشبكة وقوة الاتصال",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Button(
                                onClick = onToggleSignalMonitor,
                                modifier = Modifier.testTag("toggle_signal_monitor_btn"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = if (signalMonitor.isMonitoring) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    )
                                } else {
                                    ButtonDefaults.buttonColors()
                                }
                            ) {
                                Text(if (signalMonitor.isMonitoring) "إيقاف" else "قياس مباشر")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = signalColor.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, signalColor.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "قوة الشبكة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "$activePercent%",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = signalColor
                                    )
                                    Text(
                                        text = activeRssi?.let { "$it dBm" } ?: snapshot.signalQualityArabic,
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "قوة الاتصال",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "$connScore/100",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = signalMonitor.gatewayLatencyMs?.let { "$connGrade • ${it}ms" } ?: connGrade,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (signalMonitor.signalSamples.size >= 2) {
                            ThroughputSparkChart(
                                samples = signalMonitor.signalSamples,
                                accentColor = signalColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                                    .padding(vertical = 4.dp)
                            )
                        }

                        // Defensive Wi-Fi WPS security tip (no guessing/cracking)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "نصيحة أمان: لحماية شبكتك الشخصية عطّل ميزة WPS من إعدادات الراوتر واستخدم WPA2/WPA3.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Quick Actions Grid
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = "وصول سريع",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionCard(
                            title = "قياس السرعة",
                            subtitle = latestSpeed?.let { String.format(Locale.US, "%.1f Mbps", it.downloadMbps) } ?: "ابدأ الاختبار",
                            icon = Icons.Rounded.Speed,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = onOpenSpeedTab,
                            testTag = "quick_speed_card",
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionCard(
                            title = "الأجهزة المتصلة",
                            subtitle = if (discoveredCount > 0) "$discoveredCount جهاز مكتشف" else "افحص الشبكة",
                            icon = Icons.Rounded.Devices,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = onOpenDevicesTab,
                            testTag = "quick_devices_card",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionCard(
                            title = "إعدادات الراوتر",
                            subtitle = snapshot.gatewayIp ?: "دليل عربي شامل",
                            icon = Icons.Rounded.Router,
                            accent = MaterialTheme.colorScheme.tertiary,
                            onClick = onOpenRouterTab,
                            testTag = "quick_router_card",
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionCard(
                            title = "أدوات الفحص",
                            subtitle = "Ping • منافذ • DNS",
                            icon = Icons.Rounded.Build,
                            accent = Color(0xFFA78BFA),
                            onClick = onOpenToolsTab,
                            testTag = "quick_tools_card",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Network Telemetry Details
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "تفاصيل الاتصال الحالية",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (snapshot.wifiStandardLabel != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = snapshot.wifiStandardLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))

                        val localIp = snapshot.localIp ?: "غير متوفر"
                        TelemetryValueRow(
                            label = "عنوان IP المحلي",
                            value = localIp,
                            icon = Icons.Rounded.Language,
                            onCopy = if (snapshot.localIp != null) { { onCopyText("IP المحلي", localIp) } } else null
                        )
                        val gw = snapshot.gatewayIp ?: "غير متوفر"
                        TelemetryValueRow(
                            label = "عنوان الراوتر (البوابة الافتراضية)",
                            value = gw,
                            icon = Icons.Rounded.Router,
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            onCopy = if (snapshot.gatewayIp != null) { { onCopyText("عنوان الراوتر", gw) } } else null
                        )
                        val dnsText = snapshot.dnsServers.takeIf { it.isNotEmpty() }?.joinToString(" , ") ?: "تلقائي"
                        TelemetryValueRow(
                            label = "خوادم DNS",
                            value = dnsText,
                            icon = Icons.Rounded.Dns,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            onCopy = if (snapshot.dnsServers.isNotEmpty()) { { onCopyText("DNS", dnsText) } } else null
                        )
                        val pubIp = snapshot.publicIp ?: if (snapshot.isConnected) "اضغط تحديث" else "غير متصل"
                        TelemetryValueRow(
                            label = "عنوان IP العام ومزود الخدمة",
                            value = if (snapshot.ispName != null && snapshot.publicIp != null) {
                                "$pubIp  •  ${snapshot.ispName}"
                            } else pubIp,
                            icon = Icons.Rounded.Public,
                            monoValue = snapshot.publicIp != null,
                            onCopy = if (snapshot.publicIp != null) { { onCopyText("IP العام", snapshot.publicIp) } } else null
                        )

                        if (snapshot.gatewayIp != null) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { onOpenRouterWeb(snapshot.gatewayIp) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_open_router_admin"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.tertiary
                                )
                            ) {
                                Icon(Icons.Rounded.Router, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("فتح صفحة إعدادات الراوتر (${snapshot.gatewayIp})")
                            }
                        }
                    }
                }
            }

            // Attribution Footer Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "أدوات الشبكة • محمد القدرو",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "تصميم وتطوير محمد القدرو",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricChip(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
