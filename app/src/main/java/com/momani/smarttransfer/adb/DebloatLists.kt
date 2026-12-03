package com.momani.smarttransfer.adb

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Community debloat lists from the cleanyourtv project (MIT): one folder per TV model, each with a debloat.txt of
 * package names. We only read them; nothing is applied until the user selects and confirms.
 */
object DebloatLists {
    private const val API = "https://api.github.com/repos/Gathin23/cleanyourtv/contents/examples"
    private const val RAW = "https://raw.githubusercontent.com/Gathin23/cleanyourtv/main/examples/"
    private val PACKAGE = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")

    /** Bare package names from a list file: comments (# ...) and anything else are ignored. */
    fun parse(text: String): List<String> =
        text.lines().map { it.substringBefore('#').trim() }.filter { PACKAGE.matches(it) }.distinct()

    /** Puts the folders that look most like [info] first (by shared words in brand and model). */
    fun rank(folders: List<String>, info: DeviceInfo?): List<String> {
        val words = "${info?.brand.orEmpty()} ${info?.model.orEmpty()}".lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }.toSet()
        fun score(f: String) = f.lowercase().split(Regex("[^a-z0-9]+")).count { it in words }
        return folders.sortedWith(compareByDescending<String> { score(it) }.thenBy { it })
    }

    suspend fun folders(): List<String> = withContext(Dispatchers.IO) {
        val arr = JSONArray(get(API))
        (0 until arr.length()).map { arr.getJSONObject(it) }.filter { it.optString("type") == "dir" }.map { it.getString("name") }
    }

    suspend fun packages(folder: String): List<String> = withContext(Dispatchers.IO) {
        parse(get(RAW + URLEncoder.encode(folder, "UTF-8") + "/debloat.txt"))
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 15_000
            c.setRequestProperty("User-Agent", "MomaniSmartTransfer")
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}
