package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DeviceCategory
import com.example.data.model.DeviceScanState
import com.example.data.model.DiscoveredDevice
import com.example.ui.components.BrandHeaderBar
import com.example.ui.components.GlassCard
import com.example.ui.components.RadarSweepView
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun DevicesScreen(
    state: DeviceScanState,
    subnetLabel: String?,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onSaveAlias: (ip: String, alias: String) -> Unit,
    onCopyIp: (String) -> Unit,
    onOpenHostInWeb: (String) -> Unit,
    onQuickPingHost: (String) -> Unit,
    trustedDeviceIps: Set<String> = emptySet(),
    onToggleTrustedDevice: (String, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var selectedDevice by remember { mutableStateOf<DiscoveredDevice?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BrandHeaderBar(
                    title = "الأجهزة المتصلة بالراوتر",
                    subtitle = subnetLabel ?: "فحص الشبكة المحلية (LAN)"
                )
            }

            // Radar & Action Header Card
            item {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    borderColor = if (state.isScanning) MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RadarSweepView(
                            isScanning = state.isScanning,
                            deviceCount = state.devices.size,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(164.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = when {
                                state.isScanning -> "جاري فحص الشبكة (${state.scannedCount} / ${state.totalCount})..."
                                state.devices.isNotEmpty() -> "تم اكتشاف ${state.devices.size} جهاز نشط"
                                else -> "اضغط «فحص الأجهزة» لاكتشاف المتصلين الآن"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (state.subnetPrefix != null) {
                            Text(
                                text = "النطاق: ${state.subnetPrefix}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = state.isScanning) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { (state.scannedCount.toFloat() / state.totalCount.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.secondary,
                                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                )
                            }
                        }

                        if (state.errorMessage != null) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        if (state.isScanning) {
                            OutlinedButton(
                                onClick = onStopScan,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("stop_device_scan_btn"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("إيقاف الفحص")
                            }
                        } else {
                            Button(
                                onClick = onStartScan,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("start_device_scan_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                )
                            ) {
                                Icon(Icons.Rounded.Radar, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (state.devices.isNotEmpty()) "إعادة فحص الأجهزة" else "فحص الأجهزة المتصلة",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // Honest Android 10+ note about MAC visibility
            item {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "يقيس الفحص الاستجابة الحقيقية والمنافذ المفتوحة لكل جهاز. لعرض القائمة الكاملة أو حظر جهاز استخدم زر «إعدادات الراوتر» بسبب قيود خصوصية أندرويد 10+ على عناوين MAC.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (state.devices.isNotEmpty()) {
                item {
                    Text(
                        text = "الأجهزة المكتشفة (${state.devices.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }

                items(state.devices, key = { it.ip }) { device ->
                    DeviceCard(
                        device = device,
                        onClick = { selectedDevice = device },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else if (!state.isScanning && state.errorMessage == null) {
                item {
                    GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Devices,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "لم يتم تشغيل الفحص بعد",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "تأكد من اتصالك بالواي فاي ثم ابدأ الفحص.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    selectedDevice?.let { device ->
        DeviceDetailDialog(
            device = device,
            isTrusted = device.ip in trustedDeviceIps,
            onToggleTrusted = { trusted -> onToggleTrustedDevice(device.ip, trusted) },
            onDismiss = { selectedDevice = null },
            onSaveAlias = { alias ->
                onSaveAlias(device.ip, alias)
                selectedDevice = null
            },
            onCopyIp = { onCopyIp(device.ip) },
            onOpenWeb = {
                selectedDevice = null
                onOpenHostInWeb(device.ip)
            },
            onPing = {
                selectedDevice = null
                onQuickPingHost(device.ip)
            }
        )
    }
}

@Composable
private fun DeviceCard(
    device: DiscoveredDevice,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when {
        device.isGateway -> MaterialTheme.colorScheme.tertiary
        device.isSelf -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }
    GlassCard(
        modifier = modifier.testTag("device_card_${device.ip}"),
        borderColor = accent.copy(alpha = if (device.isGateway) 0.55f else 0.25f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(device.category),
                    contentDescription = device.category.labelAr,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = device.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (device.isGateway || device.isSelf) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = if (device.isGateway) "راوتر" else "جهازي",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = device.ip,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (device.macAddress != null) {
                    Text(
                        text = "MAC: ${device.macAddress}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (device.openPorts.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "منافذ مفتوحة: ${device.openPorts.joinToString(", ")}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (device.isSelf) "محلي" else "${device.latencyMs} ms",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
                Text(
                    text = device.category.labelAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DeviceDetailDialog(
    device: DiscoveredDevice,
    isTrusted: Boolean,
    onToggleTrusted: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSaveAlias: (String) -> Unit,
    onCopyIp: () -> Unit,
    onOpenWeb: () -> Unit,
    onPing: () -> Unit
) {
    var aliasInput by remember { mutableStateOf(device.customAlias.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(categoryIcon(device.category), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(device.displayName, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "IP: ${device.ip}\nMAC: ${device.macAddress ?: "غير متاح من Android"}\nالمضيف: ${device.hostname}\nالنوع: ${device.category.labelAr}\nالمنافذ المفتوحة: ${device.openPorts.ifEmpty { listOf("لا يوجد") }.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = aliasInput,
                    onValueChange = { aliasInput = it },
                    label = { Text("تسمية الجهاز (محلياً)") },
                    placeholder = { Text("مثال: هاتف أحمد، تلفاز الصالة") },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopyIp,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("نسخ IP")
                    }
                    OutlinedButton(
                        onClick = onPing,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Ping")
                    }
                }
                if (device.isGateway || 80 in device.openPorts || 443 in device.openPorts || 8080 in device.openPorts) {
                    Button(
                        onClick = onOpenWeb,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("فتح واجهة الجهاز بالمتصفح المدمج")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSaveAlias(aliasInput) }) {
                Text("حفظ الاسم")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق")
            }
        }
    )
}

private fun categoryIcon(category: DeviceCategory): ImageVector = when (category) {
    DeviceCategory.ROUTER -> Icons.Rounded.Router
    DeviceCategory.PHONE, DeviceCategory.SELF -> Icons.Rounded.Smartphone
    DeviceCategory.COMPUTER -> Icons.Rounded.Computer
    DeviceCategory.TV_MEDIA -> Icons.Rounded.Tv
    DeviceCategory.CAMERA_IOT -> Icons.Rounded.Videocam
    DeviceCategory.PRINTER -> Icons.Rounded.Print
    DeviceCategory.UNKNOWN -> Icons.Rounded.Devices
}
