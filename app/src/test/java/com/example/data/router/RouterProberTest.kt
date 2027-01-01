package com.example.data.router

import org.junit.Assert.assertEquals
import org.junit.Test

class RouterProberTest {
    @Test
    fun recognizesMotoLinkMl001Fingerprint() {
        assertEquals(
            "moto-link",
            RouterProber.detectBrandId("MOTO-LINK ML001 4G/3G Triple Smart Wireless-N Router")
        )
    }

    @Test
    fun onlyAllowsPrivateRouterIpv4Targets() {
        assertEquals(true, RouterProber.isPrivateRouterIpv4("192.168.1.1"))
        assertEquals(true, RouterProber.isPrivateRouterIpv4("10.0.0.1"))
        assertEquals(true, RouterProber.isPrivateRouterIpv4("172.16.0.1"))
        assertEquals(true, RouterProber.isPrivateRouterIpv4("169.254.1.1"))
        assertEquals(false, RouterProber.isPrivateRouterIpv4("8.8.8.8"))
        assertEquals(false, RouterProber.isPrivateRouterIpv4("172.32.0.1"))
        assertEquals(false, RouterProber.isPrivateRouterIpv4("router.local"))
        assertEquals(false, RouterProber.isPrivateRouterIpv4("192.168.1.256"))
    }

    @Test
    fun doesNotGuessRouterBrandFromGenericFingerprint() {
        assertEquals(null, RouterProber.detectBrandId("Embedded Linux HTTP Server"))
    }
}
