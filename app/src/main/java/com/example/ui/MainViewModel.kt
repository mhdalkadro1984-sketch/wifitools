package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.SavedRouterEntity
import com.example.data.local.SpeedTestRecord
import com.example.data.model.AppThemeMode
import com.example.data.model.DeviceScanState
import com.example.data.model.DnsState
import com.example.data.model.NetworkSnapshot
import com.example.data.model.PingState
import com.example.data.model.PortScanState
import com.example.data.model.SpeedTestPhase
import com.example.data.model.SpeedTestState
import com.example.data.model.WolState
import com.example.data.network.WifiScanSnapshot
import com.example.data.router.RouterProbeResult
import com.example.data.router.RouterProber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

data class SignalMonitorState(
    val isMonitoring: Boolean = false,
    val signalPercent: Int = 0,
    val rssiDbm: Int? = null,
    val linkSpeedMbps: Int? = null,
    val gatewayLatencyMs: Int? = null,
    val connectionScore: Int = 0,
    val connectionGradeAr: String = "—",
    val signalSamples: List<Float> = emptyList()
)

class MainViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val _network = MutableStateFlow(container.networkInfoProvider.readSnapshot())
    val network: StateFlow<NetworkSnapshot> = _network.asStateFlow()

    private val _speedTest = MutableStateFlow(SpeedTestState())
    val speedTest: StateFlow<SpeedTestState> = _speedTest.asStateFlow()

    private val _scanState = MutableStateFlow(DeviceScanState())
    private val _wifiScan = MutableStateFlow(WifiScanSnapshot())
    val wifiScan: StateFlow<WifiScanSnapshot> = _wifiScan.asStateFlow()
    private val _wifiScanBusy = MutableStateFlow(false)
    val wifiScanBusy: StateFlow<Boolean> = _wifiScanBusy.asStateFlow()
    val scanState: StateFlow<DeviceScanState> = _scanState.asStateFlow()

    private val _pingState = MutableStateFlow(PingState())
    val pingState: StateFlow<PingState> = _pingState.asStateFlow()

    private val _portScanState = MutableStateFlow(PortScanState())
    val portScanState: StateFlow<PortScanState> = _portScanState.asStateFlow()

    private val _dnsState = MutableStateFlow(DnsState())
    val dnsState: StateFlow<DnsState> = _dnsState.asStateFlow()

    private val _wolState = MutableStateFlow(WolState())
    val wolState: StateFlow<WolState> = _wolState.asStateFlow()

    private val _routerProbe = MutableStateFlow(RouterProbeResult())
    val routerProbe: StateFlow<RouterProbeResult> = _routerProbe.asStateFlow()

    private val _signalMonitor = MutableStateFlow(SignalMonitorState())
    val signalMonitor: StateFlow<SignalMonitorState> = _signalMonitor.asStateFlow()

    val speedHistory: StateFlow<List<SpeedTestRecord>> = container.repository.speedHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deviceAliasesMap: StateFlow<Map<String, String>> = container.repository.deviceAliases
        .map { list -> list.associate { it.ip to it.alias } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val trustedDeviceIps: StateFlow<Set<String>> = container.repository.trustedDeviceIps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val savedRouters: StateFlow<List<SavedRouterEntity>> = container.repository.savedRouters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val themeMode: StateFlow<AppThemeMode> = container.repository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppThemeMode.DARK)

    val completedGuideIds: StateFlow<Set<String>> = container.repository.completedGuideIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    private var speedJob: Job? = null
    private var scanJob: Job? = null
    private var pingJob: Job? = null
    private var signalJob: Job? = null

    init {
        refreshNetwork(fetchPublicIp = true)
    }

    fun refreshNetwork(fetchPublicIp: Boolean = true) {
        val current = _network.value
        val updated = container.networkInfoProvider.readSnapshot(
            existingPublicIp = current.publicIp,
            existingIsp = current.ispName
        )
        _network.value = updated

        if (fetchPublicIp && updated.isConnected) {
            viewModelScope.launch {
                _network.update { it.copy(isRefreshingPublicIp = true) }
                val (pubIp, isp) = container.networkInfoProvider.fetchPublicIpInfo()
                _network.update {
                    it.copy(
                        publicIp = pubIp ?: it.publicIp,
                        ispName = isp ?: it.ispName,
                        isRefreshingPublicIp = false
                    )
                }
            }
        }
    }

    fun probeRouterGateway(targetIp: String? = null) {
        val ip = targetIp?.takeIf { it.isNotBlank() } ?: _network.value.gatewayIp ?: "192.168.1.1"
        viewModelScope.launch {
            _routerProbe.value = RouterProbeResult(isProbing = true, checkedIp = ip)
            _routerProbe.value = RouterProber.probeRouter(ip)
        }
    }

    fun toggleLiveSignalMonitor() {
        if (_signalMonitor.value.isMonitoring) {
            signalJob?.cancel()
            _signalMonitor.update { it.copy(isMonitoring = false) }
            return
        }
        signalJob?.cancel()
        signalJob = viewModelScope.launch {
            val samples = mutableListOf<Float>()
            _signalMonitor.update { it.copy(isMonitoring = true) }
            while (isActive) {
                val snap = container.networkInfoProvider.readSnapshot(
                    existingPublicIp = _network.value.publicIp,
                    existingIsp = _network.value.ispName
                )
                _network.value = snap

                val gw = snap.gatewayIp
                val gwRttMs = if (!gw.isNullOrBlank()) measureQuickLatency(gw) else null
                val sigPct = snap.signalPercent
                samples.add(sigPct.toFloat())
                if (samples.size > 28) samples.removeAt(0)

                val score = if (snap.rssiDbm == null) 0 else {
                    computeConnectionScore(snap.isConnected, sigPct, snap.linkSpeedMbps, gwRttMs)
                }
                val grade = when {
                    !snap.isConnected -> "غير متصل"
                    snap.rssiDbm == null -> "بيانات الإشارة غير متاحة"
                    score >= 82 -> "ممتاز"
                    score >= 65 -> "جيد جداً"
                    score >= 45 -> "متوسط"
                    else -> "ضعيف"
                }

                _signalMonitor.value = SignalMonitorState(
                    isMonitoring = true,
                    signalPercent = sigPct,
                    rssiDbm = snap.rssiDbm,
                    linkSpeedMbps = snap.linkSpeedMbps,
                    gatewayLatencyMs = gwRttMs,
                    connectionScore = score,
                    connectionGradeAr = grade,
                    signalSamples = samples.toList()
                )
                delay(1200L)
            }
        }
    }

    private suspend fun measureQuickLatency(host: String): Int? = withContext(Dispatchers.IO) {
        val startNs = System.nanoTime()
        val ok = runCatching { InetAddress.getByName(host).isReachable(500) }.getOrDefault(false) ||
            runCatching {
                Socket().use { s ->
                    s.connect(InetSocketAddress(host, 80), 400)
                    true
                }
            }.getOrDefault(false) ||
            runCatching {
                Socket().use { s ->
                    s.connect(InetSocketAddress(host, 443), 400)
                    true
                }
            }.getOrDefault(false)
        if (ok) ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1) else null
    }

    private fun computeConnectionScore(
        connected: Boolean,
        signalPercent: Int,
        linkSpeedMbps: Int?,
        gatewayLatencyMs: Int?
    ): Int {
        if (!connected) return 0
        val signalPart = (signalPercent * 0.50).toInt()
        val speedPart = when {
            linkSpeedMbps == null -> 15
            linkSpeedMbps >= 300 -> 25
            linkSpeedMbps >= 100 -> 20
            linkSpeedMbps >= 40 -> 14
            else -> 8
        }
        val latencyPart = when {
            gatewayLatencyMs == null -> 10
            gatewayLatencyMs <= 8 -> 25
            gatewayLatencyMs <= 25 -> 20
            gatewayLatencyMs <= 60 -> 14
            else -> 7
        }
        return (signalPart + speedPart + latencyPart).coerceIn(0, 100)
    }

    fun startSpeedTest() {
        speedJob?.cancel()
        speedJob = viewModelScope.launch {
            refreshNetwork(fetchPublicIp = false)
            container.speedTestEngine.runSpeedTest().collect { state ->
                _speedTest.value = state
                if (state.phase == SpeedTestPhase.DONE) {
                    val label = _network.value.ssid
                        ?: if (_network.value.connectionKind.name == "CELLULAR") "بيانات الهاتف" else "الشبكة الحالية"
                    container.repository.saveSpeedTest(
                        SpeedTestRecord(
                            downloadMbps = state.downloadMbps,
                            uploadMbps = state.uploadMbps,
                            pingMs = state.pingMs,
                            jitterMs = state.jitterMs,
                            networkLabel = label
                        )
                    )
                }
            }
        }
    }

    fun stopSpeedTest() {
        speedJob?.cancel()
        _speedTest.update {
            if (it.phase in listOf(SpeedTestPhase.PING, SpeedTestPhase.DOWNLOAD, SpeedTestPhase.UPLOAD)) {
                SpeedTestState(phase = SpeedTestPhase.IDLE)
            } else {
                it
            }
        }
    }

    fun deleteSpeedRecord(id: Long) {
        viewModelScope.launch { container.repository.deleteSpeedTest(id) }
    }

    fun clearSpeedHistory() {
        viewModelScope.launch { container.repository.clearSpeedHistory() }
    }

    fun scanWifiNetworks() {
        if (_wifiScanBusy.value) return
        viewModelScope.launch {
            _wifiScanBusy.value = true
            try {
                val result = withContext(Dispatchers.IO) { container.wifiScanner.scan() }
                _wifiScan.value = result
            } finally {
                _wifiScanBusy.value = false
            }
        }
    }

    fun addHiddenWifiNetwork(ssid: String, password: String, security: String, isHidden: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val message = container.wifiScanner.suggestNetwork(ssid, password, security, isHidden)
            _wifiScan.update { it.copy(message = message) }
        }
    }

    fun startDeviceScan() {
        scanJob?.cancel()
        refreshNetwork(fetchPublicIp = false)
        val snap = _network.value
        val aliases = deviceAliasesMap.value
        scanJob = viewModelScope.launch {
            container.lanScanner.scanSubnet(
                localIp = snap.localIp,
                gatewayIp = snap.gatewayIp,
                aliases = aliases,
                subnetMask = snap.subnetMask
            ).collect { state ->
                _scanState.value = state
            }
        }
    }

    fun stopDeviceScan() {
        scanJob?.cancel()
        _scanState.update { it.copy(isScanning = false) }
    }

    fun setDeviceTrusted(ip: String, trusted: Boolean) {
        viewModelScope.launch { container.repository.setDeviceTrusted(ip, trusted) }
    }

    fun saveDeviceAlias(ip: String, alias: String) {
        viewModelScope.launch {
            container.repository.saveDeviceAlias(ip, alias)
            _scanState.update { state ->
                state.copy(
                    devices = state.devices.map { dev ->
                        if (dev.ip == ip) dev.copy(customAlias = alias.trim().ifBlank { null }) else dev
                    }
                )
            }
        }
    }

    fun runPing(host: String) {
        pingJob?.cancel()
        pingJob = viewModelScope.launch {
            container.diagnostics.runPing(host).collect { _pingState.value = it }
        }
    }

    fun runPortScan(host: String) {
        viewModelScope.launch {
            _portScanState.value = PortScanState(isRunning = true, targetHost = host)
            _portScanState.value = container.diagnostics.scanCommonPorts(host)
        }
    }

    fun runDnsLookup(domain: String) {
        viewModelScope.launch {
            _dnsState.value = DnsState(isRunning = true, domain = domain)
            _dnsState.value = container.diagnostics.lookupDns(domain)
        }
    }

    fun sendWol(mac: String, broadcastIp: String) {
        viewModelScope.launch {
            _wolState.value = WolState(isSending = true)
            _wolState.value = container.diagnostics.sendWakeOnLan(mac, broadcastIp)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { container.repository.setThemeMode(mode) }
    }

    fun toggleGuideCompleted(key: String) {
        viewModelScope.launch { container.repository.toggleGuideCompleted(key) }
    }

    fun saveRouterProfile(brandId: String, label: String, gatewayIp: String, username: String, note: String) {
        viewModelScope.launch {
            container.repository.saveRouterProfile(
                SavedRouterEntity(
                    brandId = brandId,
                    label = label.trim().ifBlank { "راوتري المنزلي" },
                    gatewayIp = gatewayIp.trim(),
                    adminUsername = username.trim().ifBlank { "admin" },
                    note = note.trim()
                )
            )
        }
    }

    fun deleteRouterProfile(id: Long) {
        viewModelScope.launch { container.repository.deleteRouterProfile(id) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
