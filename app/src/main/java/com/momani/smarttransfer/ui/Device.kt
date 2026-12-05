package com.momani.smarttransfer.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.momani.smarttransfer.R
import com.momani.smarttransfer.adb.RemoteKey
import java.text.DateFormat
import java.util.Date

@Composable
fun DeviceScreen(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val items = listOf(
        Triple(R.string.tab_remote, AppIcons.Remote, 0),
        Triple(R.string.tab_files, AppIcons.Send, 1),
        Triple(R.string.tab_apps, AppIcons.Apps, 2),
        Triple(R.string.tab_tweaks, AppIcons.Tune, 3),
        Triple(R.string.tab_tv, AppIcons.Tv, 4),
    )
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { DeviceHeader(vm) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                items.forEach { (label, icon, index) ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(icon, null, Modifier.size(24.dp)) },
                        label = { Text(stringResource(label)) },
                    )
                }
            }
        },
    ) { pad ->
        Crossfade(tab, Modifier.padding(pad).fillMaxSize(), label = "tab") { t ->
            when (t) {
                0 -> RemoteTab(vm)
                1 -> FilesTab(vm)
                2 -> AppsTab(vm)
                3 -> TweaksTab(vm)
                else -> StatsTab(vm)
            }
        }
    }
}

@Composable
private fun DeviceHeader(vm: MainViewModel) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(Brand.Header)) {
        Row(
            Modifier.statusBarsPadding().padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 18.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    vm.info?.title?.takeIf { it.isNotBlank() } ?: vm.current?.name.orEmpty(),
                    style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(9.dp).background(Color(0xFF7CFFB2), CircleShape))
                    Spacer(Modifier.width(6.dp))
                    val sub = listOfNotNull(
                        stringResource(R.string.status_connected),
                        vm.info?.androidVersion?.takeIf { it.isNotBlank() }?.let { "Android $it" },
                        vm.current?.address,
                    ).joinToString(" · ")
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            OutlinedButton(
                onClick = vm::disconnect,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                shape = MaterialTheme.shapes.medium,
            ) { Text(stringResource(R.string.disconnect)) }
        }
    }
}

// ---------------------------------------------------------------- Remote

@Composable
private fun RemoteTab(vm: MainViewModel) {
    var text by rememberSaveable { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current
    val press: (RemoteKey) -> Unit = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); vm.press(it) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        DPad(press)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ActionKey(AppIcons.Back, stringResource(R.string.key_back)) { press(RemoteKey.BACK) }
            ActionKey(AppIcons.Home, stringResource(R.string.key_home)) { press(RemoteKey.HOME) }
            ActionKey(AppIcons.Menu, stringResource(R.string.key_menu)) { press(RemoteKey.MENU) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ActionKey(AppIcons.VolDown, stringResource(R.string.key_vol_down)) { press(RemoteKey.VOLUME_DOWN) }
            ActionKey(AppIcons.Mute, stringResource(R.string.key_mute)) { press(RemoteKey.MUTE) }
            ActionKey(AppIcons.VolUp, stringResource(R.string.key_vol_up)) { press(RemoteKey.VOLUME_UP) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            ActionKey(AppIcons.Play, stringResource(R.string.key_play)) { press(RemoteKey.PLAY_PAUSE) }
            ActionKey(AppIcons.Power, stringResource(R.string.key_power), danger = true) { press(RemoteKey.POWER) }
        }
        DockCard(vm)
        SoftCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(AppIcons.Keyboard)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(stringResource(R.string.type_on_tv), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.type_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            OutlinedTextField(
                text, { text = it },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                placeholder = { Text(stringResource(R.string.type_placeholder)) },
                trailingIcon = {
                    IconButton(onClick = { vm.typeText(text); text = "" }, enabled = text.isNotEmpty()) {
                        Icon(AppIcons.Send, stringResource(R.string.send), tint = MaterialTheme.colorScheme.primary)
                    }
                },
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DPad(onKey: (RemoteKey) -> Unit) {
    Box(
        Modifier.size(272.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        PadArrow(AppIcons.Up, Modifier.align(Alignment.TopCenter).padding(top = 10.dp)) { onKey(RemoteKey.UP) }
        PadArrow(AppIcons.Down, Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)) { onKey(RemoteKey.DOWN) }
        PadArrow(AppIcons.Left, Modifier.align(Alignment.CenterStart).padding(start = 10.dp)) { onKey(RemoteKey.LEFT) }
        PadArrow(AppIcons.Right, Modifier.align(Alignment.CenterEnd).padding(end = 10.dp)) { onKey(RemoteKey.RIGHT) }
        Surface(
            onClick = { onKey(RemoteKey.OK) },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 6.dp,
            modifier = Modifier.size(108.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("OK", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

@Composable
private fun PadArrow(icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.size(64.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(34.dp), MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ActionKey(icon: ImageVector, label: String, danger: Boolean = false, onClick: () -> Unit) {
    val container = if (danger) Brand.Bad.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
    val tint = if (danger) Brand.Bad else MaterialTheme.colorScheme.primary
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(onClick = onClick, shape = RoundedCornerShape(22.dp), color = container, shadowElevation = 2.dp, modifier = Modifier.size(68.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(icon, label, Modifier.size(28.dp), tint) }
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------------------------------------------------------------- Files

@Composable
private fun FilesTab(vm: MainViewModel) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris -> vm.sendFiles(uris) }
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Brand.Hero).padding(20.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(AppIcons.Send, null, Modifier.size(34.dp), Color.White)
                    Text(stringResource(R.string.send_files_title), style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(stringResource(R.string.files_hint), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                    Button(
                        onClick = { picker.launch("*/*") },
                        modifier = Modifier.height(48.dp),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Brand.Teal),
                    ) { Text(stringResource(R.string.choose_files)) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(R.string.transfer_log), Modifier.weight(1f))
                if (vm.log.isNotEmpty()) TextButton(onClick = vm::clearLog) { Text(stringResource(R.string.clear_log)) }
            }
        }
        if (vm.log.isEmpty()) item { EmptyState(AppIcons.Download, stringResource(R.string.no_log_title), stringResource(R.string.no_log)) }
        items(vm.log) { e ->
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background((if (e.ok) Brand.Ok else Brand.Bad).copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) { Icon(if (e.ok) AppIcons.Check else AppIcons.Close, null, Modifier.size(20.dp), if (e.ok) Brand.Ok else Brand.Bad) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            fmt.format(Date(e.time)) + " · " + e.tv + (if (e.error.isNotEmpty()) " · " + e.error else ""),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Apps

@Composable
private fun AppsTab(vm: MainViewModel) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris -> vm.prepareInstall(uris) }
    val shown = vm.apps.filter { vm.appFilter.isBlank() || it.pkg.contains(vm.appFilter.trim(), ignoreCase = true) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Download)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.install_title), style = MaterialTheme.typography.titleMedium)
                }
                Text(stringResource(R.string.install_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PrimaryButton(stringResource(R.string.install_app), { picker.launch("*/*") }, icon = AppIcons.Download)
            }
        }
        item {
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Apps)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.apps_title), style = MaterialTheme.typography.titleMedium)
                }
                Text(stringResource(R.string.apps_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(stringResource(R.string.load_apps), vm::loadApps, enabled = !vm.appsLoading, icon = AppIcons.Refresh)
                    if (vm.restorable.isNotEmpty()) TonalButton(stringResource(R.string.restore_all, vm.restorable.size), vm::restoreAll)
                }
            }
        }
        item {
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Shield)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.lists_title), style = MaterialTheme.typography.titleMedium)
                }
                Text(stringResource(R.string.lists_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val name = vm.suggestedName
                if (name != null) {
                    Chip(stringResource(R.string.lists_active, name), Brand.Ok)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton(stringResource(R.string.lists_select), vm::selectSuggested, enabled = vm.apps.isNotEmpty())
                        TonalButton(stringResource(R.string.lists_clear), vm::clearSuggestions)
                    }
                    if (vm.apps.isEmpty()) Text(stringResource(R.string.lists_load_first), style = MaterialTheme.typography.bodySmall)
                } else {
                    PrimaryButton(stringResource(R.string.lists_find), vm::findLists)
                }
            }
        }
        if (vm.restorable.isNotEmpty()) item {
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Refresh)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.history_title, vm.restorable.size), style = MaterialTheme.typography.titleMedium)
                }
                vm.restorable.forEach { pkg ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(pkg, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        TextButton(onClick = { vm.restoreOne(pkg) }) { Text(stringResource(R.string.history_restore)) }
                    }
                }
            }
        }
        if (vm.apps.isNotEmpty()) {
            item {
                OutlinedTextField(
                    vm.appFilter, { vm.appFilter = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, shape = MaterialTheme.shapes.medium,
                    placeholder = { Text(stringResource(R.string.filter)) },
                    leadingIcon = { Icon(AppIcons.Search, null, Modifier.size(20.dp)) },
                )
            }
            item {
                AnimatedVisibility(vm.selected.isNotEmpty()) {
                    PrimaryButton(stringResource(R.string.turn_off_selected, vm.selected.size), vm::turnOffSelected, Modifier.fillMaxWidth(), icon = AppIcons.Power)
                }
            }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp, tonalElevation = 1.dp) {
                    Column {
                        shown.forEachIndexed { i, app ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                Modifier.fillMaxWidth().clickable(enabled = !app.isProtected) { vm.toggleSelected(app.pkg) }.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = app.pkg in vm.selected, onCheckedChange = { vm.toggleSelected(app.pkg) }, enabled = !app.isProtected)
                                Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                                    Text(app.pkg, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (app.pkg in vm.suggested) Chip(stringResource(R.string.tag_suggested), Brand.Ok)
                                        if (app.system) Chip(stringResource(R.string.tag_system), MaterialTheme.colorScheme.secondary)
                                        if (app.disabled) Chip(stringResource(R.string.tag_off), Brand.Warn)
                                        if (app.isProtected) Chip(stringResource(R.string.tag_protected), Brand.Bad)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    vm.pendingInstall?.let { p ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = vm::cancelInstall,
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(stringResource(R.string.install_confirm_title)) },
            text = {
                Text(stringResource(R.string.install_confirm, p.label, p.packageName, p.version,
                    android.text.format.Formatter.formatShortFileSize(LocalContext.current, p.sizeBytes)))
            },
            confirmButton = { PrimaryButton(stringResource(R.string.install), vm::confirmInstall) },
            dismissButton = { TextButton(onClick = vm::cancelInstall) { Text(stringResource(R.string.cancel)) } },
        )
    }
    vm.listFolders?.let { folders ->
        var query by rememberSaveable { mutableStateOf("") }
        val shownFolders = folders.filter { query.isBlank() || it.contains(query.trim(), ignoreCase = true) }.take(40)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = vm::closeLists,
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(stringResource(R.string.lists_pick_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.lists_pick_hint), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(query, { query = it }, singleLine = true, shape = MaterialTheme.shapes.medium, placeholder = { Text(stringResource(R.string.filter)) }, modifier = Modifier.fillMaxWidth())
                    Column(Modifier.height(280.dp).verticalScroll(rememberScrollState())) {
                        shownFolders.forEach { f ->
                            Text(f, Modifier.fillMaxWidth().clickable { vm.chooseList(f) }.padding(vertical = 12.dp), style = MaterialTheme.typography.bodyMedium)
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = vm::closeLists) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

// ---------------------------------------------------------------- Tweaks

@Composable
private fun TweaksTab(vm: MainViewModel) {
    LaunchedEffect(Unit) { vm.loadTweaks() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Shield)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.dns_title), style = MaterialTheme.typography.titleMedium)
                        val d = vm.dns
                        Text(
                            if (d?.on == true) stringResource(R.string.dns_state_on, d.host) else stringResource(R.string.dns_state_off),
                            style = MaterialTheme.typography.bodySmall, color = if (d?.on == true) Brand.Ok else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(stringResource(R.string.dns_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(vm.dnsHost, { vm.dnsHost = it }, label = { Text(stringResource(R.string.dns_field)) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(stringResource(R.string.turn_on), vm::enableDns)
                    TonalButton(stringResource(R.string.turn_off), vm::disableDns, enabled = vm.dns?.on == true)
                }
            }
        }
        item {
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Zap)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.anim_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.anim_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = vm.animationsFaster, onCheckedChange = vm::setAnimations)
                }
            }
        }
        item {
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Tune)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.tools_title), style = MaterialTheme.typography.titleMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TonalButton(stringResource(R.string.clear_caches), vm::clearCaches, icon = AppIcons.Trash)
                    TonalButton(stringResource(R.string.screenshot), vm::screenshot, icon = AppIcons.Camera)
                }
            }
        }
        item {
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Link)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.access_title), style = MaterialTheme.typography.titleMedium)
                }
                Text(stringResource(R.string.access_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TonalButton(stringResource(R.string.access_load), vm::loadAccess)
                val keys = vm.accessKeys
                if (vm.accessLoaded && keys == null) Text(stringResource(R.string.access_unreadable), style = MaterialTheme.typography.bodyMedium)
                keys?.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
                if (keys != null && keys.isEmpty()) Text(stringResource(R.string.access_none), style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Info)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.help_title), style = MaterialTheme.typography.titleMedium)
                }
                Text(stringResource(R.string.help_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TonalButton(stringResource(R.string.report_title), vm::openReport)
            }
        }
    }
}

// ---------------------------------------------------------------- Dock

private fun appLabel(pkg: String): String =
    pkg.substringAfterLast('.').replace('_', ' ').replaceFirstChar { it.uppercase() }

@Composable
private fun DockCard(vm: MainViewModel) {
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(AppIcons.Apps)
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.dock_title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = vm::showDockPicker) { Text(stringResource(R.string.dock_edit)) }
        }
        if (vm.dock.isEmpty()) {
            Text(stringResource(R.string.dock_empty), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                vm.dock.forEach { pkg ->
                    Surface(onClick = { vm.openDockApp(pkg) }, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(appLabel(pkg), Modifier.padding(horizontal = 16.dp, vertical = 12.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 1)
                    }
                }
            }
        }
    }
    vm.dockPicker?.let { all ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = vm::closeDockPicker,
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(stringResource(R.string.dock_pick_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (all.isEmpty()) Text(stringResource(R.string.dock_none_installed))
                    all.forEach { pkg ->
                        Row(Modifier.fillMaxWidth().clickable { vm.toggleDock(pkg) }, verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = pkg in vm.dock, onCheckedChange = { vm.toggleDock(pkg) })
                            Column {
                                Text(appLabel(pkg), style = MaterialTheme.typography.bodyMedium)
                                Text(pkg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = vm::closeDockPicker) { Text(stringResource(R.string.ok)) } },
        )
    }
}

// ---------------------------------------------------------------- TV stats

@Composable
private fun StatsTab(vm: MainViewModel) {
    LaunchedEffect(Unit) {
        while (true) {
            vm.loadStats()
            kotlinx.coroutines.delay(4000)
        }
    }
    val context = LocalContext.current
    val st = vm.stats
    fun size(kb: Long) = android.text.format.Formatter.formatShortFileSize(context, kb * 1024)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (st == null) {
            item { EmptyState(AppIcons.Tv, stringResource(R.string.stats_loading), stringResource(R.string.stats_loading_hint)) }
        } else {
            item { GaugeCard(AppIcons.Zap, stringResource(R.string.stats_memory), st.ramFraction, stringResource(R.string.stats_used_of, size(st.ramUsedKb), size(st.ramTotalKb))) }
            item { GaugeCard(AppIcons.Download, stringResource(R.string.stats_storage), st.storageFraction, stringResource(R.string.stats_used_of, size(st.storageUsedKb), size(st.storageTotalKb))) }
            item {
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(AppIcons.Tv)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.stats_screen), style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        listOfNotNull(st.screen, st.density?.let { "$it dpi" }).joinToString(" · ").ifEmpty { "—" },
                        style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            item {
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(AppIcons.Tune)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.stats_system), style = MaterialTheme.typography.titleMedium)
                    }
                    val info = vm.info
                    if (info != null) StatLine(stringResource(R.string.stats_model), info.title.ifBlank { "—" })
                    if (info != null) StatLine("Android", "${info.androidVersion} (API ${info.sdk})")
                    if (st.cores > 0) StatLine(stringResource(R.string.stats_cores), st.cores.toString())
                    st.load?.let { StatLine(stringResource(R.string.stats_load), it) }
                    st.uptimeSeconds?.let { StatLine(stringResource(R.string.stats_uptime), uptime(it)) }
                    st.temperatureC?.let { StatLine(stringResource(R.string.stats_temp), "%.0f °C".format(it)) }
                }
            }
        }
    }
}

private fun uptime(seconds: Long): String {
    val d = seconds / 86400
    val h = seconds % 86400 / 3600
    val m = seconds % 3600 / 60
    return if (d > 0) "${d}d ${h}h" else if (h > 0) "${h}h ${m}m" else "${m}m"
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun GaugeCard(icon: ImageVector, title: String, fraction: Float, detail: String) {
    val color = when {
        fraction < 0.7f -> Brand.Ok
        fraction < 0.9f -> Brand.Warn
        else -> Brand.Bad
    }
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon)
            Spacer(Modifier.width(12.dp))
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.titleLarge, color = color)
        }
        androidx.compose.material3.LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
