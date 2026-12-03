package com.momani.smarttransfer.adb

import java.io.File

/** Small, reversible settings on the TV. Each change reads the old value first so it can be put back. */
object Tweaks {
    private val HOSTNAME = Regex("[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?(\\.[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+")
    private val ANIMATION_KEYS = listOf("window_animation_scale", "transition_animation_scale", "animator_duration_scale")

    fun validHostname(host: String) = host.length <= 253 && HOSTNAME.matches(host)

    // ---- Private DNS ----
    data class Dns(val mode: String, val host: String) { val on get() = mode == "hostname" }

    suspend fun dns(s: AdbSession): Dns = Dns(
        s.shell("settings get global private_dns_mode").output.trim(),
        s.shell("settings get global private_dns_specifier").output.trim().takeIf { it != "null" }.orEmpty(),
    )

    /** Turns Private DNS on with [host], then checks the TV can still look addresses up; puts the old setting back if not. */
    suspend fun enableDns(s: AdbSession, host: String): Boolean {
        require(validHostname(host)) { "bad hostname" }
        val before = dns(s)
        s.shell("settings put global private_dns_specifier $host")
        s.shell("settings put global private_dns_mode hostname")
        val works = s.shell("ping -c 1 -W 5 example.com").ok
        if (!works) restoreDns(s, before)
        return works
    }

    suspend fun disableDns(s: AdbSession) {
        s.shell("settings put global private_dns_mode opportunistic")
    }

    private suspend fun restoreDns(s: AdbSession, before: Dns) {
        if (before.host.isNotEmpty() && validHostname(before.host)) s.shell("settings put global private_dns_specifier ${before.host}")
        s.shell("settings put global private_dns_mode ${before.mode.ifBlank { "opportunistic" }.filter { it.isLetter() }}")
    }

    // ---- Animations ----
    suspend fun animationsFaster(s: AdbSession): Boolean =
        (s.shell("settings get global window_animation_scale").output.trim().toFloatOrNull() ?: 1f) < 1f

    suspend fun setAnimations(s: AdbSession, faster: Boolean) {
        val v = if (faster) "0.5" else "1.0"
        ANIMATION_KEYS.forEach { s.shell("settings put global $it $v") }
    }

    // ---- Caches ----
    suspend fun clearCaches(s: AdbSession): Boolean = s.shell("pm trim-caches 999G").ok

    // ---- Screenshot ----
    /** Takes a screenshot on the TV and copies it to [dest] on the phone; the temporary file on the TV is removed. */
    suspend fun screenshot(s: AdbSession, dest: File): Boolean {
        val remote = "/sdcard/mst_screenshot.png"
        val taken = s.shell("screencap -p $remote").ok
        if (!taken) return false
        try { s.pull(dest, remote) } finally { s.shell("rm -f $remote") }
        return dest.length() > 0
    }

    // ---- Who may use ADB on this TV ----
    /** The names (user@computer) of the keys the TV trusts, or null when this TV doesn't let us read them. */
    suspend fun authorizedKeys(s: AdbSession): List<String>? {
        val out = s.shell("cat /data/misc/adb/adb_keys")
        if (!out.ok) return null
        return out.output.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { line ->
            line.substringAfter(' ', "").trim().ifEmpty { "(unnamed key)" }
        }
    }
}
