package com.momani.smarttransfer.adb

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume

/** Finds TVs that advertise wireless debugging on the local network (mDNS / DNS-SD). */
class Discovery(context: Context) {
    private val nsd = context.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager

    data class Found(val name: String, val host: String, val port: Int, val pairing: Boolean)

    fun scan(): Flow<Found> = callbackFlow {
        val resolveLock = Mutex() // NsdManager resolves one service at a time
        val listeners = mutableListOf<NsdManager.DiscoveryListener>()

        fun browse(type: String, pairing: Boolean) {
            val listener = object : NsdManager.DiscoveryListener {
                override fun onServiceFound(info: NsdServiceInfo) {
                    launch {
                        resolveLock.withLock {
                            resolve(info)?.let { r ->
                                @Suppress("DEPRECATION")
                                val host = r.host?.hostAddress
                                if (host != null) trySend(Found(r.serviceName, host, r.port, pairing))
                            }
                        }
                    }
                }
                override fun onServiceLost(info: NsdServiceInfo) {}
                override fun onDiscoveryStarted(serviceType: String) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            listeners += listener
            runCatching { nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener) }
        }

        browse(CONNECT_TYPE, pairing = false)
        browse(PAIRING_TYPE, pairing = true)

        awaitClose { listeners.forEach { runCatching { nsd.stopServiceDiscovery(it) } } }
    }

    @Suppress("DEPRECATION")
    private suspend fun resolve(info: NsdServiceInfo): NsdServiceInfo? = suspendCancellableCoroutine { cont ->
        runCatching {
            nsd.resolveService(info, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) { if (cont.isActive) cont.resume(null) }
                override fun onServiceResolved(serviceInfo: NsdServiceInfo) { if (cont.isActive) cont.resume(serviceInfo) }
            })
        }.onFailure { if (cont.isActive) cont.resume(null) }
    }

    private companion object {
        const val CONNECT_TYPE = "_adb-tls-connect._tcp"
        const val PAIRING_TYPE = "_adb-tls-pairing._tcp"
    }
}
