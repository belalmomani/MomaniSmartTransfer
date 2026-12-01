package com.momani.smarttransfer.adb

import android.content.Context
import java.io.File

/** Text the TV can't take through `input text` (Arabic, accents, emoji) goes through a helper that runs on the TV. */
object TextInput {
    private const val DIR = "/data/local/tmp"

    fun canType(text: String) = text.isNotEmpty() && text.length <= 200 && text.none { it.isISOControl() }

    suspend fun type(context: Context, session: AdbSession, text: String): Boolean {
        if (typeable(text)) return session.type(text)
        val helper = ensureHelper(context, session)
        val hex = text.toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }
        val out = session.shell("CLASSPATH=$helper app_process /system/bin com.momani.smarttransfer.helper.TextInjector $hex")
        return out.output.trim().endsWith("OK")
    }

    /** Pushes this app's own APK to the TV once per version; it already contains the helper class. */
    private suspend fun ensureHelper(context: Context, session: AdbSession): String {
        val apk = File(context.applicationInfo.sourceDir)
        val remote = "$DIR/mst-helper-${apk.length()}.apk"
        if (session.shell("ls $remote").ok) return remote
        session.shell("rm -f $DIR/mst-helper-*.apk")
        session.push(apk, remote)
        session.shell("chmod 444 $remote")
        return remote
    }
}
