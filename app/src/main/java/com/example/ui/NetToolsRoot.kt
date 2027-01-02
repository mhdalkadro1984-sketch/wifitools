package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.app.Activity
import android.content.Intent
import android.net.wifi.WifiNetworkSuggestion
import android.provider.Settings
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.router.RouterCatalog
import com.example.ui.screens.DevicesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RouterScreen
import com.example.ui.screens.RouterWebContext
import com.example.ui.screens.RouterWebViewScreen
import com.example.ui.screens.SpeedTestScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.WifiScreen
import com.example.ui.theme.NetToolsTheme
import kotlinx.coroutines.launch

enum class AppTab(
    val route: String,
    val labelAr: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    HOME("home", "الرئيسية", Icons.Rounded.Home, Icons.Outlined.Home),
    SPEED("speed", "السرعة", Icons.Rounded.Speed, Icons.Outlined.Speed),
    DEVICES("devices", "الأجهزة", Icons.Rounded.Devices, Icons.Outlined.Devices),
    ROUTER("router", "الراوتر", Icons.Rounded.Router, Icons.Outlined.Router),
    TOOLS("tools", "الأدوات", Icons.Rounded.Build, Icons.Outlined.Build),
    WIFI("wifi", "Wi-Fi", Icons.Rounded.Wifi, Icons.Outlined.Wifi)
}

@Composable
fun NetToolsRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val network by viewModel.network.collectAsStateWithLifecycle()
    val speedState by viewModel.speedTest.collectAsStateWithLifecycle()
    val speedHistory by viewModel.speedHistory.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val wifiScan by viewModel.wifiScan.collectAsStateWithLifecycle()
    val wifiScanBusy by viewModel.wifiScanBusy.collectAsStateWithLifecycle()
    val savedRouters by viewModel.savedRouters.collectAsStateWithLifecycle()
    val trustedDeviceIps by viewModel.trustedDeviceIps.collectAsStateWithLifecycle()
    val completedGuides by viewModel.completedGuideIds.collectAsStateWithLifecycle()
    val routerProbe by viewModel.routerProbe.collectAsStateWithLifecycle()
    val signalMonitor by viewModel.signalMonitor.collectAsStateWithLifecycle()
    val pingState by viewModel.pingState.collectAsStateWithLifecycle()
    val portScanState by viewModel.portScanState.collectAsStateWithLifecycle()
    val dnsState by viewModel.dnsState.collectAsStateWithLifecycle()
    val wolState by viewModel.wolState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var activeWebContext by remember { mutableStateOf<RouterWebContext?>(null) }
    var prefillPingHost by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshNetwork(fetchPublicIp = false)
    }

    val wifiAddNetworkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        scope.launch {
            val addResult = result.data
                ?.getIntegerArrayListExtra(Settings.EXTRA_WIFI_NETWORK_RESULT_LIST)
                ?.firstOrNull()
            val message = when {
                result.resultCode != Activity.RESULT_OK ->
                    "ألغيت إضافة الشبكة من نافذة Android."
                addResult == Settings.ADD_WIFI_RESULT_SUCCESS ->
                    "حُفظت الشبكة في إعدادات Android. تحقق من حالة الاتصال؛ الحفظ لا يعني بالضرورة الاتصال الفوري."
                addResult == Settings.ADD_WIFI_RESULT_ALREADY_EXISTS ->
                    "الشبكة محفوظة مسبقاً في Android."
                addResult == Settings.ADD_WIFI_RESULT_ADD_OR_UPDATE_FAILED ->
                    "تعذر على Android حفظ إعدادات هذه الشبكة."
                else ->
                    "أكمل Android الطلب، لكن لم تصل نتيجة تفصيلية. تحقق من قائمة شبكات Wi-Fi."
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    val requestWifiNetworkAdd: (String, String, String, Boolean) -> Unit = { ssid, password, security, isHidden ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val builder = WifiNetworkSuggestion.Builder()
                    .setSsid(ssid.trim())
                    .setIsHiddenSsid(isHidden)
                when (security) {
                    "OPEN" -> Unit
                    "WPA2" -> builder.setWpa2Passphrase(password)
                    "WPA3" -> builder.setWpa3Passphrase(password)
                    else -> throw IllegalArgumentException("نوع الحماية غير مدعوم")
                }
                val suggestion = builder.build()
                val intent = Intent(Settings.ACTION_WIFI_ADD_NETWORKS).apply {
                    putParcelableArrayListExtra(
                        Settings.EXTRA_WIFI_NETWORK_LIST,
                        arrayListOf(suggestion)
                    )
                }
                wifiAddNetworkLauncher.launch(intent)
            } catch (_: SecurityException) {
                scope.launch { snackbarHostState.showSnackbar("رفض Android طلب إضافة الشبكة؛ راجع الأذونات.") }
            } catch (_: IllegalArgumentException) {
                scope.launch { snackbarHostState.showSnackbar("بيانات الشبكة غير صالحة أو نوع الحماية غير مدعوم.") }
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10 supports WifiNetworkSuggestion, but it does not show
            // the Android 11+ add-network approval activity.
            viewModel.addHiddenWifiNetwork(ssid, password, security, isHidden)
            scope.launch {
                snackbarHostState.showSnackbar(
                    "أُرسل اقتراح الشبكة إلى نظام Android 10. النظام يقرر الاتصال؛ هذا ليس اتصالاً فورياً."
                )
            }
        } else {
            // WifiNetworkSuggestion is unavailable before Android 10.
            // Send the user to system Wi-Fi settings instead of reporting a false success.
            scope.launch {
                try {
                    context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                    snackbarHostState.showSnackbar(
                        "هذا الإصدار من Android لا يدعم إضافة الشبكة من داخل التطبيق. أضفها يدوياً من إعدادات Wi-Fi."
                    )
                } catch (_: Exception) {
                    snackbarHostState.showSnackbar(
                        "تعذر فتح إعدادات Wi-Fi. افتح إعدادات الهاتف وأضف الشبكة يدوياً."
                    )
                }
            }
        }
    }

    val copyToClipboard: (String, String) -> Unit = { label, value ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, value))
        scope.launch {
            snackbarHostState.showSnackbar("تم نسخ $label")
        }
    }

    NetToolsTheme(themeMode = themeMode) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            val webCtx = activeWebContext
            if (webCtx != null) {
                RouterWebViewScreen(
                    webContext = webCtx,
                    onClose = { activeWebContext = null },
                    onCopyUrl = { copyToClipboard("الرابط", it) }
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets.safeDrawing,
                        containerColor = MaterialTheme.colorScheme.background,
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    windowInsets = WindowInsets.navigationBars,
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    AppTab.entries.forEach { tab ->
                                        val selected = tab == currentTab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                    contentDescription = tab.labelAr
                                                )
                                            },
                                            label = { Text(tab.labelAr, maxLines = 1) },
                                            modifier = Modifier.testTag("nav_${tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                    AppTab.entries.forEach { tab ->
                                        val selected = tab == currentTab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                    contentDescription = tab.labelAr
                                                )
                                            },
                                            label = { Text(tab.labelAr, maxLines = 1) },
                                            modifier = Modifier.testTag("rail_${tab.route}")
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                when (currentTab) {
                                    AppTab.HOME -> HomeScreen(
                                        snapshot = network,
                                        signalMonitor = signalMonitor,
                                        latestSpeed = speedHistory.firstOrNull(),
                                        discoveredCount = scanState.devices.size,
                                        onRefresh = { viewModel.refreshNetwork(fetchPublicIp = true) },
                                        onToggleSignalMonitor = { viewModel.toggleLiveSignalMonitor() },
                                        onRequestLocationPermission = {
                                            val permissions = mutableListOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                permissions += Manifest.permission.NEARBY_WIFI_DEVICES
                                            }
                                            permissionLauncher.launch(permissions.toTypedArray())
                                        },
                                        onRequestPhoneStatePermission = {
                                            permissionLauncher.launch(
                                                arrayOf(Manifest.permission.READ_PHONE_STATE)
                                            )
                                        },
                                        onCopyText = copyToClipboard,
                                        onOpenSpeedTab = { currentTab = AppTab.SPEED },
                                        onOpenDevicesTab = { currentTab = AppTab.DEVICES },
                                        onOpenRouterTab = { currentTab = AppTab.ROUTER },
                                        onOpenRouterWeb = { ip ->
                                            activeWebContext = RouterWebContext(
                                                targetUrlOrIp = ip,
                                                alternateIps = RouterCatalog.commonFallbackIps
                                            )
                                        },
                                        onOpenToolsTab = { currentTab = AppTab.TOOLS }
                                    )

                                    AppTab.WIFI -> WifiScreen(
                                        state = wifiScan,
                                        isScanning = wifiScanBusy,
                                        onScan = { viewModel.scanWifiNetworks() },
                                        onRequestPermission = {
                                            val permissions = mutableListOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                permissions += Manifest.permission.NEARBY_WIFI_DEVICES
                                            }
                                            permissionLauncher.launch(permissions.toTypedArray())
                                        },
                                        onAddHiddenNetwork = { ssid, password, security ->
                                            requestWifiNetworkAdd(ssid, password, security, true)
                                        },
                                        onSuggestConnection = requestWifiNetworkAdd
                                    )

                                    AppTab.SPEED -> SpeedTestScreen(
                                        state = speedState,
                                        history = speedHistory,
                                        onStartTest = { viewModel.startSpeedTest() },
                                        onStopTest = { viewModel.stopSpeedTest() },
                                        onDeleteRecord = { viewModel.deleteSpeedRecord(it) },
                                        onClearHistory = { viewModel.clearSpeedHistory() }
                                    )

                                    AppTab.DEVICES -> DevicesScreen(
                                        state = scanState,
                                        trustedDeviceIps = trustedDeviceIps,
                                        onToggleTrustedDevice = { ip, trusted -> viewModel.setDeviceTrusted(ip, trusted) },
                                        subnetLabel = network.localIp?.let { "الشبكة الحالية: ${it.substringBeforeLast('.')}.0/24" },
                                        onStartScan = { viewModel.startDeviceScan() },
                                        onStopScan = { viewModel.stopDeviceScan() },
                                        onSaveAlias = { ip, alias -> viewModel.saveDeviceAlias(ip, alias) },
                                        onCopyIp = { copyToClipboard("عنوان IP", it) },
                                        onOpenHostInWeb = { ip ->
                                            activeWebContext = RouterWebContext(
                                                targetUrlOrIp = ip,
                                                alternateIps = RouterCatalog.commonFallbackIps
                                            )
                                        },
                                        onQuickPingHost = {
                                            prefillPingHost = it
                                            currentTab = AppTab.TOOLS
                                        }
                                    )

                                    AppTab.ROUTER -> RouterScreen(
                                        detectedGatewayIp = network.gatewayIp,
                                        routerProbe = routerProbe,
                                        savedRouters = savedRouters,
                                        completedGuideIds = completedGuides,
                                        onProbeRouter = { viewModel.probeRouterGateway(it) },
                                        onOpenRouterWeb = { ctx -> activeWebContext = ctx },
                                        onCopyText = copyToClipboard,
                                        onToggleGuideCompleted = { viewModel.toggleGuideCompleted(it) },
                                        onSaveRouterProfile = { b, l, g, u, n ->
                                            viewModel.saveRouterProfile(b, l, g, u, n)
                                            scope.launch { snackbarHostState.showSnackbar("تم حفظ الراوتر بنجاح") }
                                        },
                                        onDeleteRouterProfile = { viewModel.deleteRouterProfile(it) }
                                    )

                                    AppTab.TOOLS -> ToolsScreen(
                                        defaultGatewayIp = network.gatewayIp,
                                        prefillPingHost = prefillPingHost,
                                        pingState = pingState,
                                        portScanState = portScanState,
                                        dnsState = dnsState,
                                        wolState = wolState,
                                        themeMode = themeMode,
                                        onRunPing = { viewModel.runPing(it) },
                                        onRunPortScan = { viewModel.runPortScan(it) },
                                        onRunDnsLookup = { viewModel.runDnsLookup(it) },
                                        onSendWol = { mac, bc -> viewModel.sendWol(mac, bc) },
                                        onThemeChanged = { viewModel.setThemeMode(it) },
                                        onPrefillConsumed = { prefillPingHost = null }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
