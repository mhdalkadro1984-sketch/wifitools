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
    fun doesNotGuessRouterBrandFromGenericFingerprint() {
        assertEquals(null, RouterProber.detectBrandId("Embedded Linux HTTP Server"))
    }
}
