package com.momani.smarttransfer.adb

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/** Copies files picked on the phone into a folder on the TV, one after another, and checks each arrived intact. */
class FileSender(private val context: Context) {

    data class Outcome(val name: String, val ok: Boolean, val error: String? = null, val note: String? = null)

    /** Progress shown to the user: which file, how fast so far, and roughly how long is left. */
    data class Step(val index: Int, val total: Int, val name: String, val bytesPerSecond: Long, val secondsLeft: Long?)

    suspend fun send(
        session: AdbSession,
        uris: List<Uri>,
        folder: String = "/sdcard/Download",
        onStep: (Step) -> Unit,
    ): List<Outcome> = withContext(Dispatchers.IO) {
        val sizes = uris.map { sizeOf(it) }
        val totalBytes = sizes.sumOf { maxOf(it, 0L) }
        var sentBytes = 0L
        var spentMs = 0L
        uris.mapIndexed { i, uri ->
            val name = displayName(uri)
            val speed = if (spentMs > 0) sentBytes * 1000 / spentMs else 0L
            val left = if (speed > 0 && totalBytes > sentBytes) (totalBytes - sentBytes) / speed else null
            onStep(Step(i + 1, uris.size, name, speed, left))
            val tmp = File(context.cacheDir, "send_${System.nanoTime()}")
            val started = System.currentTimeMillis()
            try {
                val sha = MessageDigest.getInstance("SHA-256")
                val input = context.contentResolver.openInputStream(uri) ?: error("Couldn't read this file.")
                input.use { src ->
                    tmp.outputStream().use { dst ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = src.read(buf)
                            if (n < 0) break
                            sha.update(buf, 0, n)
                            dst.write(buf, 0, n)
                        }
                    }
                }
                val remote = "$folder/$name"
                session.push(tmp, remote)
                val check = verify(session, remote, tmp.length(), sha.digest().joinToString("") { "%02x".format(it) })
                sentBytes += tmp.length()
                spentMs += System.currentTimeMillis() - started
                check.copy(name = name)
            } catch (t: Throwable) {
                Outcome(name, false, t.message ?: t.javaClass.simpleName)
            } finally {
                tmp.delete()
            }
        }
    }

    /** SHA-256 when the TV can compute it, otherwise just the size. */
    private suspend fun verify(session: AdbSession, remote: String, size: Long, sha256: String): Outcome {
        val q = shellQuote(remote)
        val hash = session.shell("sha256sum $q")
        if (hash.ok) {
            val remoteHash = hash.output.trim().substringBefore(' ').lowercase()
            if (remoteHash.length == 64) {
                return if (remoteHash == sha256) Outcome("", true, note = "SHA-256 ✓") else Outcome("", false, "The copy on the TV is different (SHA-256).")
            }
        }
        val remoteSize = session.shell("stat -c %s $q").output.trim().toLongOrNull()
        return if (remoteSize == size) Outcome("", true) else Outcome("", false, "Size on the TV didn't match.")
    }

    private fun sizeOf(uri: Uri): Long = context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
        if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else -1L
    } ?: -1L

    private fun displayName(uri: Uri): String {
        val raw = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: uri.lastPathSegment ?: "file"
        return raw.replace(Regex("[/\\\\\u0000]"), "_").ifBlank { "file" }
    }
}
