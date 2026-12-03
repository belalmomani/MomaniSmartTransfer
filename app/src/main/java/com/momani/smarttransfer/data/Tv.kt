package com.momani.smarttransfer.data

import android.content.Context

/** A TV the user connected to: a display name and where to reach it on the local network. */
data class Tv(val name: String, val host: String, val port: Int, val favorite: Boolean = false) {
    val address get() = "$host:$port"
}

/** Remembers TVs in the app's private preferences. Nothing here ever leaves the phone. */
class TvStore(context: Context) {
    private val prefs = context.getSharedPreferences("tvs", Context.MODE_PRIVATE)

    fun load(): List<Tv> = prefs.getStringSet(KEY, emptySet()).orEmpty().mapNotNull { line ->
        val p = line.split(SEP)
        val port = p.getOrNull(2)?.toIntOrNull()
        if (p.size >= 3 && port != null) Tv(p[0], p[1], port, p.getOrNull(3) == "1") else null
    }.sortedWith(compareByDescending<Tv> { it.favorite }.thenBy { it.name.lowercase() })

    /** Saves [tv]; a TV that was already a favorite stays one. */
    fun save(tv: Tv) {
        val old = load().firstOrNull { it.host == tv.host }
        write(load().filterNot { it.host == tv.host } + tv.copy(favorite = tv.favorite || old?.favorite == true))
    }

    fun setFavorite(tv: Tv, favorite: Boolean) = write(load().map { if (it.host == tv.host) it.copy(favorite = favorite) else it })

    fun remove(tv: Tv) = write(load().filterNot { it.host == tv.host })

    private fun write(tvs: List<Tv>) {
        prefs.edit().putStringSet(KEY, tvs.map { listOf(it.name, it.host, it.port, if (it.favorite) 1 else 0).joinToString(SEP) }.toSet()).apply()
    }

    private companion object {
        const val KEY = "list"
        const val SEP = "\u0001"
    }
}
