package com.momani.smarttransfer.adb

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Copies files picked on the phone into a folder on the TV, one after another. */
class FileSender(private val context: Context) {

    data class Outcome(val name: String, val ok: Boolean, val error: String? = null)

    suspend fun send(
        session: AdbSession,
        uris: List<Uri>,
        folder: String = "/sdcard/Download",
        onStep: (index: Int, total: Int, name: String) -> Unit,
    ): List<Outcome> = withContext(Dispatchers.IO) {
        uris.mapIndexed { i, uri ->
            val name = displayName(uri)
            onStep(i + 1, uris.size, name)
            val tmp = File(context.cacheDir, "send_${System.nanoTime()}")
            try {
                val input = context.contentResolver.openInputStream(uri) ?: error("Couldn't read this file.")
                input.use { src -> tmp.outputStream().use { dst -> src.copyTo(dst) } }
                val remote = "$folder/$name"
                session.push(tmp, remote)
                val size = session.shell("stat -c %s " + shellQuote(remote)).output.trim().toLongOrNull()
                if (size == tmp.length()) Outcome(name, true) else Outcome(name, false, "Size on the TV didn't match.")
            } catch (t: Throwable) {
                Outcome(name, false, t.message ?: t.javaClass.simpleName)
            } finally {
                tmp.delete()
            }
        }
    }

    private fun displayName(uri: Uri): String {
        val raw = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: uri.lastPathSegment ?: "file"
        return raw.replace(Regex("[/\\\\\u0000]"), "_").ifBlank { "file" }
    }
}
