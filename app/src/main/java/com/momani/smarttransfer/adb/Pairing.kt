package com.momani.smarttransfer.adb

/**
 * Android 11+ "Pair device with pairing code".
 *
 * The usual library for this (spake2-java, pulled in by Kadb) is GPL-3.0 and cannot ship in an Apache-2.0
 * app that carries ads, so it is excluded. [Pairing] is the seam where a permissively licensed SPAKE2
 * implementation plugs in. Until it exists the app connects to TVs that are already authorised
 * (older Android TV, or a TV your phone was paired with elsewhere). See docs/ROADMAP.md, step 1.
 */
interface Pairing {
    suspend fun pair(host: String, port: Int, code: String): Result<Unit>
}

class PairingNotAvailable : Pairing {
    override suspend fun pair(host: String, port: Int, code: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Pairing is not implemented yet."))
}
