package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeMode
import com.example.data.model.DnsState
import com.example.data.model.PingState
import com.example.data.model.PortScanState
import com.example.data.model.WolState
import com.example.ui.components.BrandHeaderBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun ToolsScreen(
    defaultGatewayIp: String?,
    prefillPingHost: String?,
    pingState: PingState,
    portScanState: PortScanState,
    dnsState: DnsState,
    wolState: WolState,
    themeMode: AppThemeMode,
    onRunPing: (String) -> Unit,
    onRunPortScan: (String) -> Unit,
    onRunDnsLookup: (String) -> Unit,
    onSendWol: (mac: String, broadcast: String) -> Unit,
    onThemeChanged: (AppThemeMode) -> Unit,
    onPrefillConsumed: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pingHost by remember { mutableStateOf(pingState.host.ifBlank { defaultGatewayIp ?: "1.1.1.1" }) }
    var portTarget by remember { mutableStateOf(defaultGatewayIp ?: "192.168.1.1") }
    var dnsTarget by remember { mutableStateOf("google.com") }
    var wolMac by remember { mutableStateOf("") }
    var wolBroadcast by remember {
        val prefix = defaultGatewayIp?.substringBeforeLast('.')
        mutableStateOf(if (prefix != null && prefix.count { it == '.' } == 2) "$prefix.255" else "255.255.255.255")
    }

    LaunchedEffect(prefillPingHost) {
        if (!prefillPingHost.isNullOrBlank()) {
            pingHost = prefillPingHost
            onRunPing(prefillPingHost)
            onPrefillConsumed()
        }
    }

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
                    title = "أدوات الشبكة والإعدادات",
                    subtitle = "تصميم محمد القدرو"
                )
            }

            // Ping Tool
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolSectionTitle(
                            title = "فحص الاستجابة (Ping)",
                            icon = Icons.Rounded.NetworkCheck
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = pingHost,
                                onValueChange = { pingHost = it },
                                label = { Text("IP أو نطاق") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ping_host_input")
                            )
                            Button(
                                onClick = { onRunPing(pingHost) },
                                enabled = !pingState.isRunning,
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("run_ping_btn")
                            ) {
                                if (pingState.isRunning) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("فحص")
                                }
                            }
                        }

                        if (pingState.errorMessage != null) {
                            Text(
                                text = pingState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (pingState.entries.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniStat("أدنى", pingState.minMs?.let { "$it ms" } ?: "—", Modifier.weight(1f))
                                MiniStat("متوسط", pingState.avgMs?.let { "$it ms" } ?: "—", Modifier.weight(1f))
                                MiniStat("أعلى", pingState.maxMs?.let { "$it ms" } ?: "—", Modifier.weight(1f))
                                MiniStat("فقد", "${pingState.packetLossPercent}%", Modifier.weight(1f))
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                pingState.entries.forEach { entry ->
                                    Text(
                                        text = "#${entry.sequence}  ${entry.target}  —  ${if (entry.success) "${entry.latencyMs} ms (${entry.detail})" else entry.detail}",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.success) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Port Scanner
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolSectionTitle(
                            title = "فاحص المنافذ (Port Scanner)",
                            icon = Icons.Rounded.Security
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = portTarget,
                                onValueChange = { portTarget = it },
                                label = { Text("عنوان الهدف") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("port_host_input")
                            )
                            Button(
                                onClick = { onRunPortScan(portTarget) },
                                enabled = !portScanState.isRunning,
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("run_port_scan_btn")
                            ) {
                                if (portScanState.isRunning) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("افحص")
                                }
                            }
                        }

                        if (portScanState.errorMessage != null) {
                            Text(
                                text = portScanState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (portScanState.results.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                portScanState.results.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${item.port}  •  ${item.serviceAr}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (item.isOpen) "مفتوح (${item.latencyMs}ms)" else "مغلق",
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.isOpen) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // DNS Lookup
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolSectionTitle(
                            title = "تحليل DNS (Lookup)",
                            icon = Icons.Rounded.Dns
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = dnsTarget,
                                onValueChange = { dnsTarget = it },
                                label = { Text("اسم النطاق") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dns_input")
                            )
                            Button(
                                onClick = { onRunDnsLookup(dnsTarget) },
                                enabled = !dnsState.isRunning,
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("run_dns_btn")
                            ) {
                                if (dnsState.isRunning) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("بحث")
                                }
                            }
                        }
                        if (dnsState.errorMessage != null) {
                            Text(dnsState.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        if (dnsState.addresses.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                dnsState.elapsedMs?.let {
                                    Text("زمن الاستجابة: $it ms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                dnsState.addresses.forEach { addr ->
                                    Text(addr, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            // Wake-on-LAN
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolSectionTitle(
                            title = "تشغيل عن بُعد (Wake-on-LAN)",
                            icon = Icons.Rounded.PowerSettingsNew
                        )
                        OutlinedTextField(
                            value = wolMac,
                            onValueChange = { wolMac = it },
                            label = { Text("عنوان MAC للجهاز") },
                            placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wol_mac_input")
                        )
                        OutlinedTextField(
                            value = wolBroadcast,
                            onValueChange = { wolBroadcast = it },
                            label = { Text("عنوان البث (Broadcast)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onSendWol(wolMac, wolBroadcast) },
                            enabled = !wolState.isSending,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("send_wol_btn")
                        ) {
                            Text("إرسال حزمة الإيقاظ")
                        }
                        if (wolState.statusMessage != null) {
                            Text(
                                text = wolState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (wolState.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            // Theme Picker
            item {
                GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ToolSectionTitle(title = "مظهر التطبيق", icon = Icons.Rounded.Palette)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onThemeChanged(mode) },
                                    label = { Text(mode.labelAr) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("theme_chip_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // About & GitHub APK Build Guide
            item {
                GlassCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "حول التطبيق",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "أدوات الشبكة - محمد القدرو",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "تصميم وتطوير: محمد القدرو\nالإصدار: 1.0 (أصلي Kotlin & Jetpack Compose)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "المشروع مرفق بملف GitHub Actions (.github/workflows/android-apk.yml) لتصدير حزمة APK تلقائياً فور رفعه إلى مستودع GitHub.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolSectionTitle(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
