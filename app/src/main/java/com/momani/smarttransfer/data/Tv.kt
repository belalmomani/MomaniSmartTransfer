package com.momani.smarttransfer.data

import android.content.Context

/** A TV the user connected to: a display name and where to reach it on the local network. */
data class Tv(val name: String, val host: String, val port: Int) {
    val address get() = "$host:$port"
}

/** Remembers TVs in the app's private preferences. Nothing here ever leaves the phone. */
class TvStore(context: Context) {
    private val prefs = context.getSharedPreferences("tvs", Context.MODE_PRIVATE)

    fun load(): List<Tv> = prefs.getStringSet(KEY, emptySet()).orEmpty().mapNotNull { line ->
        val p = line.split(SEP)
        val port = p.getOrNull(2)?.toIntOrNull()
        if (p.size == 3 && port != null) Tv(p[0], p[1], port) else null
    }.sortedBy { it.name.lowercase() }

    fun save(tv: Tv) = write(load().filterNot { it.host == tv.host } + tv)

    fun remove(tv: Tv) = write(load().filterNot { it.host == tv.host })

    private fun write(tvs: List<Tv>) {
        prefs.edit().putStringSet(KEY, tvs.map { listOf(it.name, it.host, it.port).joinToString(SEP) }.toSet()).apply()
    }

    private companion object {
        const val KEY = "list"
        const val SEP = "\u0001"
    }
}
