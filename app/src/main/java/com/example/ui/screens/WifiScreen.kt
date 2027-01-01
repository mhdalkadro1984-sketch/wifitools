package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.network.NearbyWifiNetwork
import com.example.data.network.WifiScanSnapshot
import java.text.DateFormat
import java.util.Date

@Composable
fun WifiScreen(
    state: WifiScanSnapshot,
    isScanning: Boolean,
    onScan: () -> Unit,
    onRequestPermission: () -> Unit,
    onAddHiddenNetwork: (String, String, String) -> Unit,
    onSuggestConnection: (String, String, String, Boolean) -> Unit
) {
    var showHidden by remember { mutableStateOf(false) }
    var selectedNetwork by remember { mutableStateOf<NearbyWifiNetwork?>(null) }
    var connectionPassword by remember { mutableStateOf("") }
    val visibleNetworks = state.networks.filter { it.ssid != "شبكة مخفية" }
    val hiddenNetworks = state.networks.filter { it.ssid == "شبكة مخفية" }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("إدارة شبكات Wi-Fi", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("اكتشاف الشبكات القريبة وإضافة الشبكات من خلال واجهة موافقة Android الرسمية.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("فحص الشبكات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onScan, enabled = !isScanning) {
                        if (isScanning) CircularProgressIndicator() else Text("فحص الآن")
                    }
                    OutlinedButton(onClick = onRequestPermission) { Text("إذن الفحص") }
                }
                state.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (state.scannedAtMillis > 0) {
                    Text("آخر قراءة: " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(Date(state.scannedAtMillis)),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("النتائج المتاحة: ${state.networks.size}", style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("الشبكات المكتشفة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${state.networks.size} شبكة", color = MaterialTheme.colorScheme.primary)
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (visibleNetworks.isNotEmpty()) {
                item { Text("الشبكات ذات الاسم الظاهر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
                items(visibleNetworks, key = { it.bssid ?: it.ssid }) { network ->
                    WifiNetworkCard(network, onConnect = {
                        val mode = network.suggestionSecurity
                        if (mode == "OPEN") onSuggestConnection(network.ssid, "", mode, false)
                        else if (mode != null) selectedNetwork = network
                    })
                }
            }
            if (hiddenNetworks.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("شبكات مخفية مكتشفة (${hiddenNetworks.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("يعرض Android وجود الشبكة وقوة إشارتها وBSSID، لكنه لا يكشف اسم SSID المخفي من دون معرفة الاسم مسبقاً.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(hiddenNetworks, key = { it.bssid ?: "hidden-${it.rssi}-${it.frequencyMhz}" }) { network ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("شبكة مخفية", fontWeight = FontWeight.Bold)
                                Text("${network.rssi} dBm", color = MaterialTheme.colorScheme.primary)
                            }
                            Text("BSSID: ${network.bssid ?: "غير متاح"}", style = MaterialTheme.typography.bodySmall)
                            Text("النطاق: ${network.band}  •  الحماية: ${network.security}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (state.networks.isEmpty()) item {
                Text("لا توجد نتائج متاحة حالياً. تأكد من تشغيل Wi-Fi ومنح إذن الموقع وتفعيل خدمات الموقع إذا طلب النظام ذلك.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
            }
        }
        OutlinedButton(onClick = { showHidden = !showHidden }, modifier = Modifier.fillMaxWidth()) {
            Text(if (showHidden) "إخفاء إضافة شبكة" else "إضافة شبكة مخفية يدوياً")
        }
        if (showHidden) HiddenWifiForm(onAddHiddenNetwork)
        selectedNetwork?.let { network ->
            AlertDialog(
                onDismissRequest = { selectedNetwork = null; connectionPassword = "" },
                title = { Text("إضافة الشبكة عبر Android") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("الشبكة: ${network.ssid}")
                        Text("الحماية: ${network.security}")
                        OutlinedTextField(
                            value = connectionPassword,
                            onValueChange = { connectionPassword = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("كلمة المرور") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = connectionPassword.length in 8..63,
                        onClick = {
                            onSuggestConnection(network.ssid, connectionPassword, network.suggestionSecurity ?: "WPA2", false)
                            selectedNetwork = null
                            connectionPassword = ""
                        }
                    ) { Text("متابعة في نافذة Android") }
                },
                dismissButton = {
                    TextButton(onClick = { selectedNetwork = null; connectionPassword = "" }) { Text("إلغاء") }
                }
            )
        }
    }
}

@Composable
private fun WifiNetworkCard(network: NearbyWifiNetwork, onConnect: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(network.ssid, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("${network.rssi} dBm", color = MaterialTheme.colorScheme.primary)
            }
            Text("النطاق: ${network.band}   •   القناة: ${network.channel?.toString() ?: "غير محددة"}")
            Text("الحماية: ${network.security}")
            Text("BSSID: ${network.bssid ?: "غير متاح"}", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onConnect, enabled = network.suggestionSecurity != null, modifier = Modifier.fillMaxWidth()) {
                Text(if (network.suggestionSecurity == null) "طريقة الإضافة غير مدعومة هنا" else "إضافة / اتصال عبر Android")
            }
        }
    }
}

@Composable
private fun HiddenWifiForm(onAdd: (String, String, String) -> Unit) {
    var ssid by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var security by remember { mutableStateOf("WPA2") }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("بيانات الشبكة المخفية", fontWeight = FontWeight.Bold)
            OutlinedTextField(value = ssid, onValueChange = { ssid = it }, modifier = Modifier.fillMaxWidth(), label = { Text("اسم الشبكة (SSID)") }, singleLine = true)
            Text("نوع الحماية")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("WPA2", "WPA3", "OPEN").forEach { option ->
                    if (security == option) {
                        Button(onClick = { security = option }) { Text(if (option == "OPEN") "مفتوحة" else option) }
                    } else {
                        OutlinedButton(onClick = { security = option }) { Text(if (option == "OPEN") "مفتوحة" else option) }
                    }
                }
            }
            if (security != "OPEN") OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("كلمة المرور") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
            Button(onClick = {
                onAdd(ssid, password, security)
                password = ""
            }, enabled = ssid.isNotBlank() && (security == "OPEN" || password.length in 8..63), modifier = Modifier.fillMaxWidth()) {
                Text("متابعة إضافة الشبكة عبر Android")
            }
            Text("لن يتصل التطبيق بالشبكة بصمت؛ Android يدير الموافقة والاتصال. كلمة المرور لا تُحفظ داخل التطبيق.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
