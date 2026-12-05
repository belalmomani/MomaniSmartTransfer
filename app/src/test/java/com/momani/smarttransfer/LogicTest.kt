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

class StatsTest {
    @Test fun readsMeminfo() {
        val (total, available) = com.momani.smarttransfer.adb.Stats.parseMeminfo("MemTotal:  1948660 kB\nMemFree:  100 kB\nMemAvailable:   812340 kB\n")
        assertEquals(1948660L, total)
        assertEquals(812340L, available)
    }

    @Test fun readsDfEvenWhenTheDeviceNameWraps() {
        val text = "Filesystem       1K-blocks     Used Available Use% Mounted on\n/dev/block/dm-47\n   11834000  3400000   8300000  30% /data"
        assertEquals(11834000L to 3400000L, com.momani.smarttransfer.adb.Stats.parseDf(text))
    }

    @Test fun readsScreenAndDensity() {
        assertEquals("1920×1080", com.momani.smarttransfer.adb.Stats.parseScreen("Physical size: 1920x1080"))
        assertEquals("1280×720", com.momani.smarttransfer.adb.Stats.parseScreen("Physical size: 1920x1080\nOverride size: 1280x720"))
        assertEquals(240, com.momani.smarttransfer.adb.Stats.parseDensity("Physical density: 240"))
    }
}
