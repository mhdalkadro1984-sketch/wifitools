package com.example.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RouterWebSecurityTest {
    @Test
    fun allowsPrivateRouterIpv4Ranges() {
        assertTrue(isPrivateRouterIpv4("192.168.1.1"))
        assertTrue(isPrivateRouterIpv4("10.0.0.1"))
        assertTrue(isPrivateRouterIpv4("172.16.0.1"))
        assertTrue(isPrivateRouterIpv4("172.31.255.254"))
        assertTrue(isPrivateRouterIpv4("169.254.1.1"))
    }

    @Test
    fun rejectsPublicAndInvalidHosts() {
        assertFalse(isPrivateRouterIpv4("8.8.8.8"))
        assertFalse(isPrivateRouterIpv4("172.32.0.1"))
        assertFalse(isPrivateRouterIpv4("192.169.1.1"))
        assertFalse(isPrivateRouterIpv4("router.local"))
        assertFalse(isPrivateRouterIpv4("192.168.1.256"))
    }
}
