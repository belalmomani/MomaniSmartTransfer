package com.momani.smarttransfer.adb

import android.content.Context
import com.flyfishxu.kadb.Kadb
import com.flyfishxu.kadb.cert.KadbCert
import com.flyfishxu.kadb.cert.KadbCertPolicy
import com.flyfishxu.kadb.cert.OkioFilePrivateKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Path.Companion.toPath
import java.io.File

data class ShellOut(val output: String, val exitCode: Int) {
    val ok get() = exitCode == 0
}

data class DeviceInfo(val brand: String, val model: String, val androidVersion: String, val sdk: Int) {
    val title get() = listOf(brand, model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { model }
}

/** The phone's ADB identity: one RSA key kept in app-private storage, created on first use. */
object AdbIdentity {
    @Volatile private var ready = false

    fun ensure(context: Context) {
        if (ready) return
        synchronized(this) {
            if (ready) return
            val key = File(context.filesDir, "adb_key")
            KadbCert.configure(
                store = OkioFilePrivateKeyStore(privateKeyPath = key.absolutePath.toPath()),
                policy = KadbCertPolicy(),
            )
            KadbCert.ensureReady()
            ready = true
        }
    }
}

/** One live ADB connection to one TV. Every call runs off the main thread. */
class AdbSession private constructor(private val adb: Kadb) : AutoCloseable {

    suspend fun shell(command: String): ShellOut = withContext(Dispatchers.IO) {
        val r = adb.shell(command)
        ShellOut(r.output, r.exitCode)
    }

    suspend fun push(file: File, remotePath: String) = withContext(Dispatchers.IO) {
        adb.push(file, remotePath)
    }

    suspend fun pull(dst: File, remotePath: String) = withContext(Dispatchers.IO) {
        adb.pull(dst, remotePath)
    }

    /** Installs one APK, or all the splits of one app, in a single session. */
    suspend fun install(apks: List<File>) = withContext(Dispatchers.IO) {
        adb.installMultiple(apks, "-r")
    }

    suspend fun info(): DeviceInfo {
        val out = shell(
            "getprop ro.product.brand; getprop ro.product.model; getprop ro.build.version.release; getprop ro.build.version.sdk",
        ).output.lines().map { it.trim() }
        return DeviceInfo(
            brand = out.getOrNull(0).orEmpty().replaceFirstChar { it.uppercase() },
            model = out.getOrNull(1).orEmpty(),
            androidVersion = out.getOrNull(2).orEmpty(),
            sdk = out.getOrNull(3)?.toIntOrNull() ?: 0,
        )
    }

    override fun close() {
        runCatching { adb.close() }
    }

    companion object {
        /** Connects and proves the TV answers. Throws with the underlying reason when it can't. */
        suspend fun open(context: Context, host: String, port: Int): AdbSession = withContext(Dispatchers.IO) {
            AdbIdentity.ensure(context)
            val adb = Kadb.create(host, port, connectTimeout = 5_000, socketTimeout = 20_000)
            val session = AdbSession(adb)
            try {
                check(session.shell("echo ok").output.trim() == "ok") { "The TV did not answer." }
            } catch (t: Throwable) {
                session.close()
                throw t
            }
            session
        }
    }
}

/** Quotes [s] so the TV's shell reads it as one literal word. */
fun shellQuote(s: String): String = "'" + s.replace("'", "'\\''") + "'"
