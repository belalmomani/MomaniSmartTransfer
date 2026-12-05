package com.momani.smarttransfer.adb

import android.content.Context
import android.util.Base64
import androidx.core.content.pm.PackageInfoCompat
import com.momani.smarttransfer.tvime.TvTextIme
import kotlinx.coroutines.delay
import java.io.File

enum class TypeResult { OK, NO_FIELD, INSTALL_FAILED, FAILED }

/**
 * Typing on the TV. Plain ASCII goes through `input text`. Anything else (Arabic, accents, emoji) uses a small
 * screen-less keyboard that lives in this same app: the app installs itself on the TV once, switches the TV's
 * keyboard to it for a moment, sends the text, and switches back.
 */
object TextInput {
    private const val PKG = "com.momani.smarttransfer"
    private const val IME = "$PKG/.tvime.TvTextIme"

    fun canType(text: String) = text.isNotEmpty() && text.length <= 200 && text.none { it.isISOControl() }

    suspend fun type(context: Context, session: AdbSession, text: String): TypeResult {
        if (typeable(text)) return if (session.type(text)) TypeResult.OK else TypeResult.FAILED
        if (!ensureInstalled(context, session)) return TypeResult.INSTALL_FAILED

        val previous = session.shell("settings get secure default_input_method").output.trim()
        try {
            session.shell("ime enable $IME")
            if (previous != IME) session.shell("ime set $IME")
            val message = Base64.encodeToString(text.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            repeat(4) { attempt ->
                delay(if (attempt == 0) 800L else 500L) // the keyboard needs a moment to start
                val out = session.shell("am broadcast -a ${TvTextIme.ACTION_TEXT} -p $PKG --es ${TvTextIme.EXTRA_MSG} '$message'")
                if (out.output.contains("data=\"OK\"")) return TypeResult.OK
            }
            return TypeResult.NO_FIELD
        } finally {
            if (previous.isNotBlank() && previous != "null" && previous != IME) session.shell("ime set ${shellQuote(previous)}")
        }
    }

    /** Makes sure this app (and so the keyboard) is on the TV at the same version as on the phone. */
    private suspend fun ensureInstalled(context: Context, session: AdbSession): Boolean {
        val wanted = PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))
        if (installedVersion(session) >= wanted) return true
        val info = context.applicationInfo
        val files = listOf(File(info.sourceDir)) + info.splitSourceDirs.orEmpty().map { File(it) }
        runCatching { session.install(files) }
        return installedVersion(session) >= wanted
    }

    private suspend fun installedVersion(session: AdbSession): Long {
        val dump = session.shell("dumpsys package $PKG | grep versionCode").output
        return Regex("versionCode=(\\d+)").find(dump)?.groupValues?.get(1)?.toLongOrNull() ?: -1L
    }
}
