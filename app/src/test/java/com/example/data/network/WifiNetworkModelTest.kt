package com.example.data.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WifiNetworkModelTest {
    @Test
    fun mapsCommonChannelsAcrossBands() {
        assertEquals(1, network(2412).channel)
        assertEquals(6, network(2437).channel)
        assertEquals(14, network(2484).channel)
        assertEquals(36, network(5180).channel)
        assertEquals(1, network(5955).channel)
    }

    @Test
    fun identifiesFrequencyBands() {
        assertEquals("2.4 GHz", network(2412).band)
        assertEquals("5 GHz", network(5180).band)
        assertEquals("6 GHz", network(5955).band)
    }

    @Test
    fun classifiesSupportedAndUnsupportedSecurity() {
        assertEquals("WPA2", network(2412, "[WPA2-PSK-CCMP][ESS]").suggestionSecurity)
        assertEquals("WPA3", network(2412, "[WPA3-SAE-CCMP][ESS]").suggestionSecurity)
        assertEquals("OPEN", network(2412, "[ESS]").suggestionSecurity)
        assertNull(network(2412, "[WEP][ESS]").suggestionSecurity)
        assertNull(network(2412, "[WPA-EAP-CCMP][ESS]").suggestionSecurity)
        assertNull(network(2412, "[OWE][ESS]").suggestionSecurity)
    }

    @Test
    fun doesNotInventConnectionDetailsForHiddenSsid() {
        val hidden = network(2412, "[ESS]", "شبكة مخفية")
        assertEquals("شبكة مخفية", hidden.ssid)
        assertNull(hidden.suggestionSecurity)
    }

    private fun network(
        frequency: Int,
        capabilities: String = "[ESS]",
        ssid: String = "TestNetwork"
    ) = NearbyWifiNetwork(
        ssid = ssid,
        bssid = "00:11:22:33:44:55",
        rssi = -55,
        frequencyMhz = frequency,
        capabilities = capabilities
    )
}
