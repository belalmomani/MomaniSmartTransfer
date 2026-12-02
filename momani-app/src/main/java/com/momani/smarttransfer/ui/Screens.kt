package com.momani.smarttransfer.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date
import com.momani.smarttransfer.R
import com.momani.smarttransfer.adb.RemoteKey
import com.momani.smarttransfer.data.Tv

@Composable
fun App(vm: MainViewModel, onRequestLocalNetwork: () -> Unit) {
    MomaniTheme {
        Surface(Modifier.fillMaxSize()) {
            if (vm.session == null) HomeScreen(vm, onRequestLocalNetwork) else DeviceScreen(vm)
            vm.busy?.let { text ->
                AlertDialog(
                    onDismissRequest = {},
                    confirmButton = {},
                    text = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        CircularProgressIndicator(); Text(text)
                    } },
                )
            }
            vm.message?.let { msg ->
                AlertDialog(
                    onDismissRequest = vm::dismissMessage,
                    confirmButton = { TextButton(onClick = vm::dismissMessage) { Text(stringResource(R.string.ok)) } },
                    text = { Text(msg) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(vm: MainViewModel, onRequestLocalNetwork: () -> Unit) {
    var host by rememberSaveable { mutableStateOf("") }
    var port by rememberSaveable { mutableStateOf("") }
    var pairTarget by rememberSaveable { mutableStateOf<String?>(null) } // "host:port"

    var showAbout by rememberSaveable { mutableStateOf(false) }
    Scaffold(topBar = { TopAppBar(
        title = { Text(stringResource(R.string.app_name)) },
        actions = { TextButton(onClick = { showAbout = true }) { Text(stringResource(R.string.about)) } },
    ) }) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!vm.localNetworkGranted) item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.local_network_needed))
                        Button(onClick = onRequestLocalNetwork) { Text(stringResource(R.string.grant)) }
                    }
                }
            }
            item { Text(stringResource(R.string.setup_hint), style = MaterialTheme.typography.bodyMedium) }

            if (vm.saved.isNotEmpty()) {
                item { Text(stringResource(R.string.saved_tvs), style = MaterialTheme.typography.titleMedium) }
                items(vm.saved, key = { it.host }) { tv ->
                    TvCard((if (tv.favorite) "★ " else "") + tv.name, tv.address) {
                        TextButton(onClick = { vm.toggleFavorite(tv) }) { Text(if (tv.favorite) "★" else "☆") }
                        TextButton(onClick = { vm.forget(tv) }) { Text(stringResource(R.string.forget)) }
                        Button(onClick = { vm.connect(tv) }) { Text(stringResource(R.string.connect)) }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.nearby_tvs), style = MaterialTheme.typography.titleMedium)
                    if (vm.scanning) TextButton(onClick = vm::stopScan) { Text(stringResource(R.string.stop)) }
                    else TextButton(onClick = vm::startScan) { Text(stringResource(R.string.scan)) }
                }
            }
            if (vm.found.isEmpty()) item {
                Text(stringResource(if (vm.scanning) R.string.scanning else R.string.nothing_found), style = MaterialTheme.typography.bodyMedium)
            }
            items(vm.found, key = { "${it.host}-${it.pairing}" }) { f ->
                TvCard(f.name, "${f.host}:${f.port}") {
                    if (f.pairing) OutlinedButton(onClick = { host = f.host; port = f.port.toString(); pairTarget = "${f.host}:${f.port}" }) { Text(stringResource(R.string.pair)) }
                    else Button(onClick = { vm.connect(Tv(f.name, f.host, f.port)) }) { Text(stringResource(R.string.connect)) }
                }
            }

            item { Text(stringResource(R.string.manual_title), style = MaterialTheme.typography.titleMedium) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(host, { host = it }, label = { Text(stringResource(R.string.host_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(port, { port = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.port_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.connectManual(host, port) }) { Text(stringResource(R.string.connect)) }
                        OutlinedButton(onClick = { pairTarget = "$host:$port" }) { Text(stringResource(R.string.pair)) }
                    }
                }
            }
        }
    }

    if (showAbout) AboutDialog { showAbout = false }

    pairTarget?.let {
        var code by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pairTarget = null },
            title = { Text(stringResource(R.string.pair_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.pair_hint))
                    OutlinedTextField(host, { host = it }, label = { Text(stringResource(R.string.host_label)) }, singleLine = true)
                    OutlinedTextField(port, { port = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.pairing_port_label)) }, singleLine = true)
                    OutlinedTextField(code, { code = it.filter(Char::isDigit).take(6) }, label = { Text(stringResource(R.string.pairing_code_label)) }, singleLine = true)
                }
            },
            confirmButton = { Button(onClick = { vm.pair(host, port, code); pairTarget = null }) { Text(stringResource(R.string.pair)) } },
            dismissButton = { TextButton(onClick = { pairTarget = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun TvCard(title: String, subtitle: String, actions: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { actions() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeviceScreen(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(vm.info?.title ?: vm.current?.name.orEmpty()) },
                actions = { TextButton(onClick = vm::disconnect) { Text(stringResource(R.string.disconnect)) } },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            PrimaryScrollableTabRow(selectedTabIndex = tab, edgePadding = 0.dp) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.tab_remote)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.tab_files)) })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(stringResource(R.string.tab_apps)) })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text(stringResource(R.string.tab_tweaks)) })
            }
            when (tab) {
                0 -> RemoteTab(vm)
                1 -> FilesTab(vm)
                2 -> AppsTab(vm)
                else -> TweaksTab(vm)
            }
        }
    }
}

@Composable
private fun RemoteTab(vm: MainViewModel) {
    var text by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        KeyRow(vm, "▲" to RemoteKey.UP)
        KeyRow(vm, "◀" to RemoteKey.LEFT, "OK" to RemoteKey.OK, "▶" to RemoteKey.RIGHT)
        KeyRow(vm, "▼" to RemoteKey.DOWN)
        Spacer(Modifier.height(8.dp))
        KeyRow(vm, stringResource(R.string.key_back) to RemoteKey.BACK, stringResource(R.string.key_home) to RemoteKey.HOME, stringResource(R.string.key_menu) to RemoteKey.MENU)
        KeyRow(vm, "−" to RemoteKey.VOLUME_DOWN, stringResource(R.string.key_mute) to RemoteKey.MUTE, "+" to RemoteKey.VOLUME_UP)
        KeyRow(vm, "⏯" to RemoteKey.PLAY_PAUSE, "⏻" to RemoteKey.POWER)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(text, { text = it }, label = { Text(stringResource(R.string.type_on_tv)) }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.typeText(text) }, enabled = text.isNotEmpty()) { Text(stringResource(R.string.send)) }
    }
}

@Composable
private fun KeyRow(vm: MainViewModel, vararg keys: Pair<String, RemoteKey>) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        keys.forEach { (label, key) -> FilledTonalButton(onClick = { vm.press(key) }) { Text(label) } }
    }
}

@Composable
private fun FilesTab(vm: MainViewModel) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris -> vm.sendFiles(uris) }
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.files_hint))
        Button(onClick = { picker.launch("*/*") }) { Text(stringResource(R.string.choose_files)) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.transfer_log), style = MaterialTheme.typography.titleMedium)
            if (vm.log.isNotEmpty()) TextButton(onClick = vm::clearLog) { Text(stringResource(R.string.clear_log)) }
        }
        if (vm.log.isEmpty()) Text(stringResource(R.string.no_log))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vm.log) { e ->
                Column {
                    Text((if (e.ok) "✓ " else "✗ ") + e.name)
                    Text(fmt.format(Date(e.time)) + " · " + e.tv + (if (e.error.isNotEmpty()) " · " + e.error else ""), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun AppsTab(vm: MainViewModel) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris -> vm.prepareInstall(uris) }
    val shown = vm.apps.filter { vm.appFilter.isBlank() || it.pkg.contains(vm.appFilter.trim(), ignoreCase = true) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text(stringResource(R.string.install_title), style = MaterialTheme.typography.titleMedium) }
        item { Text(stringResource(R.string.install_hint)) }
        item { Button(onClick = { picker.launch("*/*") }) { Text(stringResource(R.string.install_app)) } }
        item { Spacer(Modifier.height(8.dp)) }
        item { Text(stringResource(R.string.apps_title), style = MaterialTheme.typography.titleMedium) }
        item { Text(stringResource(R.string.apps_hint)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = vm::loadApps, enabled = !vm.appsLoading) { Text(stringResource(R.string.load_apps)) }
                if (vm.restorable.isNotEmpty()) OutlinedButton(onClick = vm::restoreAll) { Text(stringResource(R.string.restore_all, vm.restorable.size)) }
            }
        }
        if (vm.apps.isNotEmpty()) {
            item { OutlinedTextField(vm.appFilter, { vm.appFilter = it }, label = { Text(stringResource(R.string.filter)) }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item { Button(onClick = vm::turnOffSelected, enabled = vm.selected.isNotEmpty()) { Text(stringResource(R.string.turn_off_selected, vm.selected.size)) } }
            items(shown, key = { it.pkg }) { app ->
                Row(Modifier.fillMaxWidth().clickable(enabled = !app.isProtected) { vm.toggleSelected(app.pkg) }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = app.pkg in vm.selected, onCheckedChange = { vm.toggleSelected(app.pkg) }, enabled = !app.isProtected)
                    Column {
                        Text(app.pkg)
                        val tags = listOfNotNull(
                            if (app.system) stringResource(R.string.tag_system) else null,
                            if (app.disabled) stringResource(R.string.tag_off) else null,
                            if (app.isProtected) stringResource(R.string.tag_protected) else null,
                        )
                        if (tags.isNotEmpty()) Text(tags.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
    vm.pendingInstall?.let { p ->
        AlertDialog(
            onDismissRequest = vm::cancelInstall,
            title = { Text(stringResource(R.string.install_confirm_title)) },
            text = { Text(stringResource(R.string.install_confirm, p.label, p.packageName, p.version, android.text.format.Formatter.formatShortFileSize(androidx.compose.ui.platform.LocalContext.current, p.sizeBytes))) },
            confirmButton = { Button(onClick = vm::confirmInstall) { Text(stringResource(R.string.install)) } },
            dismissButton = { TextButton(onClick = vm::cancelInstall) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private const val SITE = "https://belalmomani.github.io/GitHubPages/momani-smart-transfer/"

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.about_version, version))
                Text(stringResource(R.string.about_license))
                TextButton(onClick = { uri.openUri(SITE) }) { Text(stringResource(R.string.about_website)) }
                TextButton(onClick = { uri.openUri(SITE + "privacy-policy.html") }) { Text(stringResource(R.string.about_privacy)) }
                TextButton(onClick = { uri.openUri(SITE + "delete-data.html") }) { Text(stringResource(R.string.about_delete)) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
    )
}

@Composable
private fun TweaksTab(vm: MainViewModel) {
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.loadTweaks() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.dns_title), style = MaterialTheme.typography.titleMedium)
                    val d = vm.dns
                    Text(if (d?.on == true) stringResource(R.string.dns_state_on, d.host) else stringResource(R.string.dns_state_off))
                    Text(stringResource(R.string.dns_hint), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(vm.dnsHost, { vm.dnsHost = it }, label = { Text(stringResource(R.string.dns_field)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = vm::enableDns) { Text(stringResource(R.string.turn_on)) }
                        OutlinedButton(onClick = vm::disableDns, enabled = d?.on == true) { Text(stringResource(R.string.turn_off)) }
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.anim_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.anim_hint), style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = vm.animationsFaster, onCheckedChange = vm::setAnimations)
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.tools_title), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = vm::clearCaches) { Text(stringResource(R.string.clear_caches)) }
                        OutlinedButton(onClick = vm::screenshot) { Text(stringResource(R.string.screenshot)) }
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.access_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.access_hint), style = MaterialTheme.typography.bodySmall)
                    Button(onClick = vm::loadAccess) { Text(stringResource(R.string.access_load)) }
                    val keys = vm.accessKeys
                    if (vm.accessLoaded && keys == null) Text(stringResource(R.string.access_unreadable))
                    keys?.forEach { Text("• $it") }
                    if (keys != null && keys.isEmpty()) Text(stringResource(R.string.access_none))
                }
            }
        }
    }
}
