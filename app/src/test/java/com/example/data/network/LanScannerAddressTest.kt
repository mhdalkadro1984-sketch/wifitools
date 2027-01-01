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

    @Test fun validatesContiguousSubnetMasks() {
        assertTrue(LanScanner.isContiguousMask(LanScanner.ipv4ToLong("255.255.255.0")!!))
        assertTrue(LanScanner.isContiguousMask(LanScanner.ipv4ToLong("255.255.254.0")!!))
        assertFalse(LanScanner.isContiguousMask(LanScanner.ipv4ToLong("255.0.255.0")!!))
    }
}
