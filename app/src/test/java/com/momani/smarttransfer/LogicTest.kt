package com.momani.smarttransfer

import com.momani.smarttransfer.adb.DebloatLists
import com.momani.smarttransfer.adb.DeviceInfo
import com.momani.smarttransfer.adb.TvApp
import com.momani.smarttransfer.adb.Tweaks
import com.momani.smarttransfer.adb.shellQuote
import com.momani.smarttransfer.adb.typeable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    @Test fun listParsingKeepsOnlyBarePackageNames() {
        val text = "# header\ncom.vendor.ads  # tracker\n\nnot a package\ncom.vendor.ads\norg.example.app\n"
        assertEquals(listOf("com.vendor.ads", "org.example.app"), DebloatLists.parse(text))
    }

    @Test fun rankingPutsTheClosestTvFirst() {
        val ranked = DebloatLists.rank(listOf("sony-bravia-x80", "xiaomi-mi-box-s", "tcl-65c635"), DeviceInfo("Xiaomi", "Mi Box S", "9", 28))
        assertEquals("xiaomi-mi-box-s", ranked.first())
    }

    @Test fun coreSystemPackagesAreProtected() {
        assertTrue(TvApp("android", true, false).isProtected)
        assertTrue(TvApp("com.android.settings", true, false).isProtected)
        assertTrue(TvApp("com.google.android.tvlauncher", true, false).isProtected)
        assertFalse(TvApp("com.vendor.ads", true, false).isProtected)
    }

    @Test fun shellQuoteKeepsOneWord() {
        assertEquals("'it'\\''s'", shellQuote("it's"))
    }

    @Test fun plainTextTypingRules() {
        assertTrue(typeable("hello world"))
        assertFalse(typeable("100%"))
        assertFalse(typeable("مرحبا"))
        assertFalse(typeable(""))
    }

    @Test fun dnsHostnamesMustBeNames() {
        assertTrue(Tweaks.validHostname("dns.google"))
        assertFalse(Tweaks.validHostname("8.8.8.8 ; reboot"))
        assertFalse(Tweaks.validHostname("localhost"))
    }
}
