package com.momani.smarttransfer.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.momani.smarttransfer.R

@Composable
fun App(vm: MainViewModel, onRequestLocalNetwork: () -> Unit) {
    MomaniTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (vm.showWelcome) {
                WelcomeScreen(onStart = vm::dismissWelcome)
            } else {
                Crossfade(vm.session != null, label = "screen") { connected ->
                    if (connected) DeviceScreen(vm) else HomeScreen(vm, onRequestLocalNetwork)
                }
            }
            if (vm.showReport) ReportDialog(vm)
            vm.busy?.let { text ->
                Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
                    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface, tonalElevation = 6.dp) {
                        Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            CircularProgressIndicator(Modifier.padding(2.dp))
                            Text(text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            vm.message?.let { msg ->
                AlertDialog(
                    onDismissRequest = vm::dismissMessage,
                    shape = MaterialTheme.shapes.extraLarge,
                    confirmButton = { TextButton(onClick = vm::dismissMessage) { Text(stringResource(R.string.ok)) } },
                    text = { Text(msg, style = MaterialTheme.typography.bodyMedium) },
                )
            }
        }
    }
}
