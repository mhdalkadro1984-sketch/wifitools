package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
    onAddHiddenNetwork: (String, String, String) -> Unit
) {
    var showHidden by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("إدارة شبكات Wi-Fi", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("اكتشاف الشبكات القريبة وإضافة شبكة مخفية عبر واجهات Android الرسمية.", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            items(state.networks, key = { it.bssid ?: it.ssid }) { network -> WifiNetworkCard(network) }
            if (state.networks.isEmpty()) item {
                Text("لا توجد نتائج متاحة حالياً. تأكد من تشغيل Wi-Fi ومنح إذن الموقع وتفعيل خدمات الموقع إذا طلب النظام ذلك.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
            }
        }
        OutlinedButton(onClick = { showHidden = !showHidden }, modifier = Modifier.fillMaxWidth()) {
            Text(if (showHidden) "إخفاء إضافة شبكة" else "إضافة شبكة مخفية يدوياً")
        }
        if (showHidden) HiddenWifiForm(onAddHiddenNetwork)
    }
}

@Composable
private fun WifiNetworkCard(network: NearbyWifiNetwork) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(network.ssid, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("${network.rssi} dBm", color = MaterialTheme.colorScheme.primary)
            }
            Text("النطاق: ${network.band}   •   القناة: ${network.channel?.toString() ?: "غير محددة"}")
            Text("الحماية: ${network.security}")
            Text("BSSID: ${network.bssid ?: "غير متاح"}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HiddenWifiForm(onAdd: (String, String, String) -> Unit) {
    var ssid by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var security by remember { mutableStateOf("WPA2") }
    var expanded by remember { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("بيانات الشبكة المخفية", fontWeight = FontWeight.Bold)
            OutlinedTextField(value = ssid, onValueChange = { ssid = it }, modifier = Modifier.fillMaxWidth(), label = { Text("اسم الشبكة (SSID)") }, singleLine = true)
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(value = security, onValueChange = {}, readOnly = true, modifier = Modifier.menuAnchor().fillMaxWidth(), label = { Text("نوع الحماية") })
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    listOf("WPA2", "WPA3", "OPEN").forEach { option ->
                        DropdownMenuItem(text = { Text(if (option == "OPEN") "مفتوحة" else option) }, onClick = { security = option; expanded = false })
                    }
                }
            }
            if (security != "OPEN") OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(), label = { Text("كلمة المرور") }, singleLine = true)
            Button(onClick = { onAdd(ssid, password, security) }, enabled = ssid.isNotBlank() && (security == "OPEN" || password.length >= 8), modifier = Modifier.fillMaxWidth()) {
                Text("إرسال اقتراح الاتصال إلى Android")
            }
            Text("لن يتصل التطبيق بالشبكة بصمت؛ Android يدير الموافقة والاتصال. كلمة المرور لا تُحفظ داخل التطبيق.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
