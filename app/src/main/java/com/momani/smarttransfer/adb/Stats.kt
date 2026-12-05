package com.momani.smarttransfer.adb

/** A snapshot of the TV: memory, storage, screen and system load. */
data class TvStats(
    val ramTotalKb: Long, val ramAvailableKb: Long,
    val storageTotalKb: Long, val storageUsedKb: Long,
    val screen: String?, val density: Int?,
    val cores: Int, val load: String?, val uptimeSeconds: Long?, val temperatureC: Float?,
) {
    val ramUsedKb get() = (ramTotalKb - ramAvailableKb).coerceAtLeast(0)
    val ramFraction get() = if (ramTotalKb > 0) ramUsedKb.toFloat() / ramTotalKb else 0f
    val storageFraction get() = if (storageTotalKb > 0) storageUsedKb.toFloat() / storageTotalKb else 0f
}

object Stats {
    private const val SEP = "=====MST====="

    suspend fun read(s: AdbSession): TvStats? {
        val out = s.shell(
            "cat /proc/meminfo; echo $SEP; df -k /data; echo $SEP; wm size; echo $SEP; wm density; echo $SEP; " +
                "grep -c ^processor /proc/cpuinfo; echo $SEP; cat /proc/loadavg; echo $SEP; cat /proc/uptime; echo $SEP; " +
                "cat /sys/class/thermal/thermal_zone0/temp",
        ).output
        val parts = out.split(SEP).map { it.trim() }
        if (parts.size < 7) return null
        val (ramTotal, ramAvail) = parseMeminfo(parts[0])
        val storage = parseDf(parts[1])
        return TvStats(
            ramTotal, ramAvail,
            storage?.first ?: 0, storage?.second ?: 0,
            parseScreen(parts[2]), parseDensity(parts[3]),
            parts[4].trim().toIntOrNull() ?: 0,
            parts[5].split(' ').firstOrNull()?.takeIf { it.isNotBlank() },
            parts[6].split(' ').firstOrNull()?.toDoubleOrNull()?.toLong(),
            parts.getOrNull(7)?.trim()?.toFloatOrNull()?.let { if (it > 1000f) it / 1000f else it },
        )
    }

    /** (total, available) in kB from /proc/meminfo. */
    fun parseMeminfo(text: String): Pair<Long, Long> {
        fun kb(name: String) = Regex("^$name:\\s+(\\d+)", RegexOption.MULTILINE).find(text)?.groupValues?.get(1)?.toLongOrNull()
        val total = kb("MemTotal") ?: 0L
        val available = kb("MemAvailable") ?: ((kb("MemFree") ?: 0L) + (kb("Buffers") ?: 0L) + (kb("Cached") ?: 0L))
        return total to available
    }

    /** (total, used) in kB from `df -k`; a long device name may wrap onto its own line, so read it as tokens. */
    fun parseDf(text: String): Pair<Long, Long>? {
        val tokens = text.lines().drop(1).joinToString(" ").split(Regex("\\s+")).filter { it.isNotEmpty() }
        val i = tokens.indexOfFirst { t -> t.all { it.isDigit() } }
        if (i < 0 || i + 1 >= tokens.size) return null
        val total = tokens[i].toLongOrNull() ?: return null
        val used = tokens[i + 1].toLongOrNull() ?: return null
        return total to used
    }

    /** "Physical size: 1920x1080" (or an override) -> "1920×1080". */
    fun parseScreen(text: String): String? {
        val m = Regex("(Override|Physical) size:\\s*(\\d+)x(\\d+)").findAll(text).lastOrNull() ?: return null
        return "${m.groupValues[2]}×${m.groupValues[3]}"
    }

    fun parseDensity(text: String): Int? =
        Regex("(Override|Physical) density:\\s*(\\d+)").findAll(text).lastOrNull()?.groupValues?.get(2)?.toIntOrNull()
}
