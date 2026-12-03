package com.momani.smarttransfer.data

import android.content.Context
import com.momani.smarttransfer.adb.FileSender

/** What this app has turned off on each TV, so "Restore" can undo exactly that and nothing else. */
class DisabledStore(context: Context) {
    private val prefs = context.getSharedPreferences("disabled", Context.MODE_PRIVATE)

    fun list(host: String): List<String> = prefs.getStringSet(host, emptySet()).orEmpty().sorted()

    fun add(host: String, pkg: String) = prefs.edit().putStringSet(host, prefs.getStringSet(host, emptySet()).orEmpty() + pkg).apply()

    fun remove(host: String, pkg: String) = prefs.edit().putStringSet(host, prefs.getStringSet(host, emptySet()).orEmpty() - pkg).apply()
}

data class LogEntry(val time: Long, val tv: String, val name: String, val ok: Boolean, val error: String)

/** The transfer log: the last 200 files sent, kept only on this phone. */
class TransferLog(context: Context) {
    private val prefs = context.getSharedPreferences("log", Context.MODE_PRIVATE)

    fun load(): List<LogEntry> = prefs.getString(KEY, "").orEmpty().lines().mapNotNull { line ->
        val p = line.split(SEP)
        val time = p.getOrNull(0)?.toLongOrNull()
        if (p.size == 5 && time != null) LogEntry(time, p[1], p[2], p[3] == "1", p[4]) else null
    }

    fun add(tv: String, outcomes: List<FileSender.Outcome>) {
        val now = System.currentTimeMillis()
        val added = outcomes.map { LogEntry(now, tv, it.name.clean(), it.ok, (it.error ?: it.note).orEmpty().clean()) }
        write((added.reversed() + load()).take(200))
    }

    fun clear() = prefs.edit().remove(KEY).apply()

    private fun write(entries: List<LogEntry>) {
        prefs.edit().putString(KEY, entries.joinToString("\n") { listOf(it.time, it.tv.clean(), it.name, if (it.ok) 1 else 0, it.error).joinToString(SEP) }).apply()
    }

    private fun String.clean() = replace("\n", " ").replace(SEP, " ")

    private companion object {
        const val KEY = "entries"
        const val SEP = "\u0001"
    }
}
