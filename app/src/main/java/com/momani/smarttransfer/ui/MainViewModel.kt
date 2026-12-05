package com.momani.smarttransfer.ui

import android.app.Application
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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
import com.momani.smarttransfer.adb.DebloatLists
import com.momani.smarttransfer.adb.launchApp
import com.momani.smarttransfer.adb.listUserPackages
import com.momani.smarttransfer.adb.Stats
import com.momani.smarttransfer.adb.TextInput
import com.momani.smarttransfer.adb.TvStats
import com.momani.smarttransfer.adb.TypeResult
import com.momani.smarttransfer.adb.Tweaks
import com.momani.smarttransfer.adb.TvApp
import com.momani.smarttransfer.adb.listApps
import com.momani.smarttransfer.adb.setEnabled
import com.momani.smarttransfer.data.DisabledStore
import com.momani.smarttransfer.data.DockStore
import com.momani.smarttransfer.data.Onboarding
import com.momani.smarttransfer.data.LogEntry
import com.momani.smarttransfer.data.TransferLog
import com.momani.smarttransfer.adb.DeviceInfo
import com.momani.smarttransfer.adb.Discovery
import com.momani.smarttransfer.adb.FileSender
import com.momani.smarttransfer.adb.Pairing
import com.momani.smarttransfer.adb.KadbPairing
import com.momani.smarttransfer.adb.WrongPairingCode
import com.momani.smarttransfer.adb.RemoteKey
import com.momani.smarttransfer.adb.press
import com.momani.smarttransfer.adb.type
import com.momani.smarttransfer.data.Tv
import com.momani.smarttransfer.data.TvStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = TvStore(app)
    private val discovery = Discovery(app)
    private val sender = FileSender(app)
    private val installer = ApkInstaller(app)
    private val disabledStore = DisabledStore(app)
    private val logStore = TransferLog(app)
    private val dockStore = DockStore(app)
    private val onboarding = Onboarding(app)
    private val pairing: Pairing = KadbPairing(app)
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

    var showWelcome by mutableStateOf(!onboarding.done); private set
    var showReport by mutableStateOf(false); private set

    var dock by mutableStateOf<List<String>>(emptyList()); private set
    var dockPicker by mutableStateOf<List<String>?>(null); private set

    var listFolders by mutableStateOf<List<String>?>(null); private set
    var suggested by mutableStateOf<Set<String>>(emptySet()); private set
    var suggestedName by mutableStateOf<String?>(null); private set

    var stats by mutableStateOf<TvStats?>(null); private set
    private var statsBusy = false

    var dns by mutableStateOf<Tweaks.Dns?>(null); private set
    var dnsHost by mutableStateOf("dns.google")
    var animationsFaster by mutableStateOf(false); private set
    var accessKeys by mutableStateOf<List<String>?>(null); private set
    var accessLoaded by mutableStateOf(false); private set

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
                dock = dockStore.list(tv.host)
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
        dns = null
        stats = null
        dock = emptyList()
        dockPicker = null
        suggested = emptySet()
        suggestedName = null
        accessKeys = null
        accessLoaded = false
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
            val result = pairing.pair(host.trim(), port, code)
            busy = null
            result
                .onSuccess {
                    // The TV advertises a separate "connect" port; if we've seen it, go straight in.
                    val target = found.firstOrNull { it.host == host.trim() && !it.pairing }
                    if (target != null) connect(Tv(target.name, target.host, target.port)) else message = str(R.string.paired)
                }
                .onFailure {
                    message = if (it is WrongPairingCode) str(R.string.pairing_wrong_code)
                    else str(R.string.pairing_failed, it.message ?: it.javaClass.simpleName)
                }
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
        viewModelScope.launch {
            val needsKeyboard = !com.momani.smarttransfer.adb.typeable(text)
            if (needsKeyboard) busy = str(R.string.typing)
            val result = TextInput.type(getApplication(), s, text)
            busy = null
            when (result) {
                TypeResult.OK -> {}
                TypeResult.NO_FIELD -> message = str(R.string.type_needs_field)
                TypeResult.INSTALL_FAILED -> message = str(R.string.type_install_failed)
                TypeResult.FAILED -> message = str(R.string.key_failed)
            }
        }
    }

    fun sendFiles(uris: List<Uri>) {
        val s = session ?: return
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val results = sender.send(s, uris) { st ->
                busy = if (st.bytesPerSecond > 0 && st.secondsLeft != null) {
                    str(R.string.sending_file_eta, st.index, st.total, st.name, "%.1f".format(st.bytesPerSecond / 1_048_576.0), duration(st.secondsLeft))
                } else str(R.string.sending_file, st.index, st.total, st.name)
            }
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

    private fun duration(seconds: Long): String =
        if (seconds < 90) "${seconds} s" else "${(seconds + 30) / 60} min"

    fun toggleFavorite(tv: Tv) {
        store.setFavorite(tv, !tv.favorite)
        saved = store.load()
    }

    fun loadTweaks() {
        val s = session ?: return
        viewModelScope.launch {
            dns = runCatching { Tweaks.dns(s) }.getOrNull()
            animationsFaster = runCatching { Tweaks.animationsFaster(s) }.getOrDefault(false)
        }
    }

    fun enableDns() {
        val s = session ?: return
        val host = dnsHost.trim()
        if (!Tweaks.validHostname(host)) { message = str(R.string.dns_bad_host); return }
        viewModelScope.launch {
            busy = str(R.string.working)
            val ok = runCatching { Tweaks.enableDns(s, host) }.getOrDefault(false)
            busy = null
            message = if (ok) str(R.string.dns_on) else str(R.string.dns_failed)
            loadTweaks()
        }
    }

    fun disableDns() {
        val s = session ?: return
        viewModelScope.launch {
            runCatching { Tweaks.disableDns(s) }
            loadTweaks()
        }
    }

    fun setAnimations(faster: Boolean) {
        val s = session ?: return
        viewModelScope.launch {
            runCatching { Tweaks.setAnimations(s, faster) }
            animationsFaster = faster
        }
    }

    fun clearCaches() {
        val s = session ?: return
        viewModelScope.launch {
            busy = str(R.string.working)
            val ok = runCatching { Tweaks.clearCaches(s) }.getOrDefault(false)
            busy = null
            message = str(if (ok) R.string.caches_cleared else R.string.key_failed)
        }
    }

    fun screenshot() {
        val s = session ?: return
        viewModelScope.launch {
            busy = str(R.string.working)
            val tmp = File(getApplication<Application>().cacheDir, "tv_shot.png")
            val ok = runCatching { Tweaks.screenshot(s, tmp) }.getOrDefault(false)
            val saved = ok && saveScreenshot(tmp)
            tmp.delete()
            busy = null
            message = str(if (saved) R.string.screenshot_saved else R.string.screenshot_failed)
        }
    }

    private fun saveScreenshot(file: File): Boolean = runCatching {
        val ctx = getApplication<Application>()
        val name = "tv_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MomaniSmartTransfer")
            }
            val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("no uri")
            (ctx.contentResolver.openOutputStream(uri) ?: error("no stream")).use { out -> file.inputStream().use { it.copyTo(out) } }
        } else {
            file.copyTo(File(ctx.getExternalFilesDir(Environment.DIRECTORY_PICTURES), name), overwrite = true)
        }
        true
    }.getOrDefault(false)

    fun loadAccess() {
        val s = session ?: return
        viewModelScope.launch {
            accessKeys = runCatching { Tweaks.authorizedKeys(s) }.getOrNull()
            accessLoaded = true
        }
    }

    fun loadStats() {
        val s = session ?: return
        if (statsBusy) return
        statsBusy = true
        viewModelScope.launch {
            stats = runCatching { Stats.read(s) }.getOrNull() ?: stats
            statsBusy = false
        }
    }

    fun dismissWelcome() {
        onboarding.done = true
        showWelcome = false
    }

    fun openReport() { showReport = true }
    fun closeReport() { showReport = false }

    // ---- remote dock ----
    fun openDockApp(pkg: String) {
        val s = session ?: return
        viewModelScope.launch { if (!runCatching { s.launchApp(pkg) }.getOrDefault(false)) message = str(R.string.app_not_openable) }
    }

    fun showDockPicker() {
        val s = session ?: return
        viewModelScope.launch {
            busy = str(R.string.working)
            dockPicker = runCatching { s.listUserPackages() }.getOrElse { message = str(R.string.apps_failed); null }
            busy = null
        }
    }

    fun toggleDock(pkg: String) {
        val host = current?.host ?: return
        dock = dockStore.toggle(host, pkg)
    }

    fun closeDockPicker() { dockPicker = null }

    // ---- debloat lists ----
    fun findLists() {
        viewModelScope.launch {
            busy = str(R.string.working)
            listFolders = runCatching { DebloatLists.rank(DebloatLists.folders(), info) }
                .getOrElse { message = str(R.string.lists_failed); null }
            busy = null
        }
    }

    fun closeLists() { listFolders = null }

    fun chooseList(folder: String) {
        viewModelScope.launch {
            busy = str(R.string.working)
            runCatching { DebloatLists.packages(folder) }
                .onSuccess {
                    suggested = it.toSet()
                    suggestedName = folder
                    listFolders = null
                    if (apps.isEmpty()) loadApps()
                }
                .onFailure { message = str(R.string.lists_failed) }
            busy = null
        }
    }

    fun clearSuggestions() {
        suggested = emptySet()
        suggestedName = null
    }

    fun selectSuggested() {
        selected.clear()
        selected += apps.filter { it.pkg in suggested && !it.isProtected && !it.disabled }.map { it.pkg }
    }

    fun restoreOne(pkg: String) {
        val s = session ?: return
        val host = current?.host ?: return
        viewModelScope.launch {
            if (runCatching { s.setEnabled(pkg, true) }.getOrDefault(false)) disabledStore.remove(host, pkg) else message = str(R.string.key_failed)
            restorable = disabledStore.list(host)
            loadApps()
        }
    }

    fun dismissMessage() { message = null }

    override fun onCleared() {
        stopScan()
        session?.close()
    }
}
