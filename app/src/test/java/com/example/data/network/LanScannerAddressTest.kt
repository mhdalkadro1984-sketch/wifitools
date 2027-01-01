package com.example.data.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanScannerAddressTest {
    @Test fun parsesIpv4WithoutSignedOverflow() {
        assertEquals(0xC0A80101L, LanScanner.ipv4ToLong("192.168.1.1"))
        assertEquals("192.168.1.1", LanScanner.longToIpv4(0xC0A80101L))
    }

    @Test fun rejectsMalformedIpv4() {
        assertNull(LanScanner.ipv4ToLong("192.168.1"))
        assertNull(LanScanner.ipv4ToLong("192.168.1.256"))
        assertNull(LanScanner.ipv4ToLong("192.168.-1.1"))
    }

    @Test fun parsesOnlyValidNeighborMacAddresses() {
        val entries = sequenceOf(
            "IP address HW type Flags HW address Mask Device",
            "192.168.1.1 0x1 0x2 AA:BB:CC:DD:EE:FF * wlan0",
            "192.168.1.2 0x1 0x0 11:22:33:44:55:66 * wlan0",
            "192.168.1.3 0x1 0x2 00:00:00:00:00:00 * wlan0",
            "192.168.1.256 0x1 0x2 11:22:33:44:55:66 * wlan0"
        )
        assertEquals(
            mapOf("192.168.1.1" to "aa:bb:cc:dd:ee:ff"),
            LanScanner.parseArpTable(entries)
        )
    }

    @Test fun validatesContiguousSubnetMasks() {
        assertTrue(LanScanner.isContiguousMask(LanScanner.ipv4ToLong("255.255.255.0")!!))
        assertTrue(LanScanner.isContiguousMask(LanScanner.ipv4ToLong("255.255.254.0")!!))
        assertFalse(LanScanner.isContiguousMask(LanScanner.ipv4ToLong("255.0.255.0")!!))
    }
}
