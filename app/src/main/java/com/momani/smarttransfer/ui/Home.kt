package com.momani.smarttransfer.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.momani.smarttransfer.R
import com.momani.smarttransfer.data.Tv

private const val SITE = "https://belalmomani.github.io/GitHubPages/momani-smart-transfer/"

@Composable
fun HomeScreen(vm: MainViewModel, onRequestLocalNetwork: () -> Unit) {
    var host by rememberSaveable { mutableStateOf("") }
    var port by rememberSaveable { mutableStateOf("") }
    var pairTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var manualOpen by rememberSaveable { mutableStateOf(false) }
    val pad = Modifier.padding(horizontal = 16.dp)

    LazyColumn(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { BrandHeader(onAbout = { showAbout = true }) }

        if (!vm.localNetworkGranted) item {
            SoftCard(pad) {
                Text(stringResource(R.string.local_network_needed), style = MaterialTheme.typography.bodyMedium)
                PrimaryButton(stringResource(R.string.grant), onRequestLocalNetwork)
            }
        }

        if (vm.saved.isEmpty()) item { StepsCard(pad) }

        if (vm.saved.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.saved_tvs), pad) }
            items(vm.saved, key = { it.host }) { tv ->
                TvCard(
                    title = tv.name, subtitle = tv.address, modifier = pad,
                    favorite = tv.favorite, onFavorite = { vm.toggleFavorite(tv) },
                ) {
                    TextButton(onClick = { vm.forget(tv) }) { Text(stringResource(R.string.forget)) }
                    PrimaryButton(stringResource(R.string.connect), { vm.connect(tv) })
                }
            }
        }

        item {
            Row(pad.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PulseDot(vm.scanning)
                Spacer(Modifier.width(8.dp))
                SectionTitle(stringResource(R.string.nearby_tvs), Modifier.weight(1f))
                if (vm.scanning) TextButton(onClick = vm::stopScan) { Text(stringResource(R.string.stop)) }
                else TextButton(onClick = vm::startScan) { Text(stringResource(R.string.scan)) }
            }
        }
        if (vm.found.isEmpty()) item {
            EmptyState(
                AppIcons.Wifi,
                stringResource(if (vm.scanning) R.string.scanning else R.string.nothing_found_title),
                stringResource(R.string.nothing_found),
            )
        }
        items(vm.found, key = { "${it.host}-${it.pairing}" }) { f ->
            TvCard(
                title = f.name, subtitle = "${f.host}:${f.port}", modifier = pad,
                tag = if (f.pairing) stringResource(R.string.needs_pairing) to Brand.Warn else stringResource(R.string.ready) to Brand.Ok,
            ) {
                if (f.pairing) TonalButton(stringResource(R.string.pair), { host = f.host; port = f.port.toString(); pairTarget = "${f.host}:${f.port}" })
                else PrimaryButton(stringResource(R.string.connect), { vm.connect(Tv(f.name, f.host, f.port)) })
            }
        }

        item {
            SoftCard(pad) {
                Row(Modifier.fillMaxWidth().clickable { manualOpen = !manualOpen }, verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Link)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.manual_title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Icon(AppIcons.Chevron, null, Modifier.size(22.dp).rotate(if (manualOpen) 90f else 0f), MaterialTheme.colorScheme.outline)
                }
                AnimatedVisibility(manualOpen) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(host, { host = it }, label = { Text(stringResource(R.string.host_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium)
                        OutlinedTextField(port, { port = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.port_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(stringResource(R.string.connect), { vm.connectManual(host, port) })
                            TonalButton(stringResource(R.string.pair), { pairTarget = "$host:$port" })
                        }
                    }
                }
            }
        }
    }

    if (showAbout) AboutDialog(onDismiss = { showAbout = false }, onReport = { showAbout = false; vm.openReport() })

    pairTarget?.let {
        var code by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pairTarget = null },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(stringResource(R.string.pair_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.pair_hint), style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(host, { host = it }, label = { Text(stringResource(R.string.host_label)) }, singleLine = true, shape = MaterialTheme.shapes.medium)
                    OutlinedTextField(port, { port = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.pairing_port_label)) }, singleLine = true, shape = MaterialTheme.shapes.medium)
                    OutlinedTextField(code, { code = it.filter(Char::isDigit).take(6) }, label = { Text(stringResource(R.string.pairing_code_label)) }, singleLine = true, shape = MaterialTheme.shapes.medium)
                }
            },
            confirmButton = { PrimaryButton(stringResource(R.string.pair), { vm.pair(host, port, code); pairTarget = null }) },
            dismissButton = { TextButton(onClick = { pairTarget = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun StepsCard(modifier: Modifier) {
    SoftCard(modifier) {
        Text(stringResource(R.string.steps_title), style = MaterialTheme.typography.titleMedium)
        listOf(R.string.step_1, R.string.step_2, R.string.step_3).forEachIndexed { i, res ->
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    "${i + 1}",
                    Modifier.size(28.dp).background(MaterialTheme.colorScheme.primary, CircleShape).padding(top = 3.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.width(12.dp))
                Text(stringResource(res), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun AboutDialog(onDismiss: () -> Unit, onReport: () -> Unit) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text(stringResource(R.string.app_name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.about_version, version), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.about_license), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { uri.openUri(SITE) }) { Text(stringResource(R.string.about_website)) }
                TextButton(onClick = { uri.openUri(SITE + "privacy-policy.html") }) { Text(stringResource(R.string.about_privacy)) }
                TextButton(onClick = { uri.openUri(SITE + "delete-data.html") }) { Text(stringResource(R.string.about_delete)) }
                TextButton(onClick = onReport) { Text(stringResource(R.string.report_title)) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
    )
}
