package com.momani.smarttransfer.adb

import android.content.Context
import com.flyfishxu.kadb.Kadb
import com.flyfishxu.kadb.exception.AdbPairAuthException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Android 11+ "Pair device with pairing code". */
interface Pairing {
    suspend fun pair(host: String, port: Int, code: String): Result<Unit>
}

class WrongPairingCode(message: String?) : Exception(message)

/**
 * Pairs through Kadb. Kadb's pairing needs a SPAKE2 library; the GPL one is excluded from this app and
 * replaced by our own Apache-2.0 implementation in `com.flyfish233.crypto.spake2` (same package and method names,
 * so Kadb calls it unchanged). See docs/ROADMAP.md.
 */
class KadbPairing(private val context: Context) : Pairing {
    override suspend fun pair(host: String, port: Int, code: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            AdbIdentity.ensure(context)
            Kadb.pair(host, port, code)
            Result.success(Unit)
        } catch (e: AdbPairAuthException) {
            Result.failure(WrongPairingCode(e.message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
