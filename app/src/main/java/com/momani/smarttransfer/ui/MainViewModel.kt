package com.momani.smarttransfer.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.momani.smarttransfer.R
import com.momani.smarttransfer.adb.AdbSession
import com.momani.smarttransfer.adb.ApkInstaller
import com.momani.smarttransfer.adb.ApkPackage
import com.momani.smarttransfer.adb.TextInput
import com.momani.smarttransfer.adb.TvApp
import com.momani.smarttransfer.adb.listApps
import com.momani.smarttransfer.adb.setEnabled
import com.momani.smarttransfer.data.DisabledStore
import com.momani.smarttransfer.data.LogEntry
import com.momani.smarttransfer.data.TransferLog
import com.momani.smarttransfer.adb.DeviceInfo
import com.momani.smarttransfer.adb.Discovery
import com.momani.smarttransfer.adb.FileSender
import com.momani.smarttransfer.adb.Pairing
import com.momani.smarttransfer.adb.PairingNotAvailable
import com.momani.smarttransfer.adb.RemoteKey
import com.momani.smarttransfer.adb.press
import com.momani.smarttransfer.adb.type
import com.momani.smarttransfer.data.Tv
import com.momani.smarttransfer.data.TvStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = TvStore(app)
    private val discovery = Discovery(app)
    private val sender = FileSender(app)
    private val installer = ApkInstaller(app)
    private val disabledStore = DisabledStore(app)
    private val logStore = TransferLog(app)
    private val pairing: Pairing = PairingNotAvailable()
    private var scanJob: Job? = null

    var saved by mutableStateOf(store.load()); private set
    val found = mutableStateListOf<Discovery.Found>()
    var scanning by mutableStateOf(false); private set
    var localNetworkGranted by mutableStateOf(true)

    var session by mutableStateOf<AdbSession?>(null); private set
    var current by mutableStateOf<Tv?>(null); private set
    var info by mutableStateOf<DeviceInfo?>(null); private set

    /** Non-null while something is running; shown as a small progress dialog. */
    var busy by mutableStateOf<String?>(null); private set
    var message by mutableStateOf<String?>(null); private set
    var log by mutableStateOf(logStore.load()); private set

    var apps by mutableStateOf<List<TvApp>>(emptyList()); private set
    var appsLoading by mutableStateOf(false); private set
    var appFilter by mutableStateOf("")
    val selected = mutableStateListOf<String>()
    var pendingInstall by mutableStateOf<ApkPackage?>(null); private set
    var restorable by mutableStateOf<List<String>>(emptyList()); private set

    private fun str(id: Int, vararg args: Any) = getApplication<Application>().getString(id, *args)

    fun startScan() {
        if (scanJob?.isActive == true) return
        found.clear()
        scanning = true
        scanJob = viewModelScope.launch {
            discovery.scan().collect { f ->
                if (found.none { it.host == f.host && it.pairing == f.pairing }) found += f
            }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        scanning = false
    }

    fun connect(tv: Tv) {
        viewModelScope.launch {
            busy = str(R.string.connecting, tv.name)
            try {
                val s = AdbSession.open(getApplication(), tv.host, tv.port)
                val i = runCatching { s.info() }.getOrNull()
                session = s
                current = tv
                info = i
                restorable = disabledStore.list(tv.host)
                store.save(tv.copy(name = i?.title?.takeIf { it.isNotBlank() } ?: tv.name))
                saved = store.load()
                stopScan()
            } catch (t: Throwable) {
                message = str(R.string.connect_failed, t.message ?: t.javaClass.simpleName)
            } finally {
                busy = null
            }
        }
    }

    fun connectManual(host: String, portText: String) {
        val port = portText.trim().ifEmpty { "5555" }.toIntOrNull()
        if (host.isBlank() || port == null || port !in 1..65535) {
            message = str(R.string.bad_address)
            return
        }
        connect(Tv(host.trim(), host.trim(), port))
    }

    fun forget(tv: Tv) {
        store.remove(tv)
        saved = store.load()
    }

    fun disconnect() {
        session?.close()
        session = null
        current = null
        info = null
        apps = emptyList()
        selected.clear()
        startScan()
    }

    fun pair(host: String, portText: String, code: String) {
        val port = portText.trim().toIntOrNull()
        if (host.isBlank() || port == null || code.length != 6) {
            message = str(R.string.bad_pairing_input)
            return
        }
        viewModelScope.launch {
            busy = str(R.string.pairing_busy)
            pairing.pair(host.trim(), port, code)
                .onSuccess { message = str(R.string.paired) }
                .onFailure { message = str(R.string.pairing_unavailable) }
            busy = null
        }
    }

    fun press(key: RemoteKey) {
        val s = session ?: return
        viewModelScope.launch { if (!s.press(key)) message = str(R.string.key_failed) }
    }

    fun typeText(text: String) {
        val s = session ?: return
        if (!TextInput.canType(text)) {
            message = str(R.string.cant_type)
            return
        }
        viewModelScope.launch { if (!TextInput.type(getApplication(), s, text)) message = str(R.string.type_failed) }
    }

    fun sendFiles(uris: List<Uri>) {
        val s = session ?: return
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val results = sender.send(s, uris) { i, n, name -> busy = str(R.string.sending_file, i, n, name) }
            logStore.add(info?.title ?: current?.name.orEmpty(), results)
            log = logStore.load()
            busy = null
        }
    }

    fun clearLog() {
        logStore.clear()
        log = emptyList()
    }

    fun prepareInstall(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            busy = str(R.string.preparing)
            installer.prepare(uris)
                .onSuccess { pendingInstall = it }
                .onFailure { message = str(R.string.install_failed, it.message ?: it.javaClass.simpleName) }
            busy = null
        }
    }

    fun cancelInstall() {
        pendingInstall?.cleanup()
        pendingInstall = null
    }

    fun confirmInstall() {
        val s = session ?: return
        val pkg = pendingInstall ?: return
        pendingInstall = null
        viewModelScope.launch {
            busy = str(R.string.installing, pkg.label)
            runCatching { s.install(pkg.files) }
                .onSuccess { message = str(R.string.installed, pkg.label) }
                .onFailure { message = str(R.string.install_failed, it.message ?: it.javaClass.simpleName) }
            pkg.cleanup()
            busy = null
        }
    }

    fun loadApps() {
        val s = session ?: return
        viewModelScope.launch {
            appsLoading = true
            apps = runCatching { s.listApps() }.getOrElse { message = str(R.string.apps_failed); emptyList() }
            selected.clear()
            appsLoading = false
        }
    }

    fun toggleSelected(pkg: String) {
        if (!selected.remove(pkg)) selected += pkg
    }

    fun turnOffSelected() {
        val s = session ?: return
        val host = current?.host ?: return
        val todo = selected.toList()
        viewModelScope.launch {
            busy = str(R.string.working)
            var failed = 0
            for (pkg in todo) {
                if (runCatching { s.setEnabled(pkg, false) }.getOrDefault(false)) disabledStore.add(host, pkg) else failed++
            }
            restorable = disabledStore.list(host)
            busy = null
            message = if (failed == 0) str(R.string.turned_off, todo.size) else str(R.string.turned_off_some_failed, failed)
            loadApps()
        }
    }

    fun restoreAll() {
        val s = session ?: return
        val host = current?.host ?: return
        viewModelScope.launch {
            busy = str(R.string.working)
            var failed = 0
            for (pkg in disabledStore.list(host)) {
                if (runCatching { s.setEnabled(pkg, true) }.getOrDefault(false)) disabledStore.remove(host, pkg) else failed++
            }
            restorable = disabledStore.list(host)
            busy = null
            message = if (failed == 0) str(R.string.restored) else str(R.string.turned_off_some_failed, failed)
            loadApps()
        }
    }

    fun dismissMessage() { message = null }

    override fun onCleared() {
        stopScan()
        session?.close()
    }
}
