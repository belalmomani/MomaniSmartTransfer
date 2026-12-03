package com.momani.smarttransfer.ui

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.momani.smarttransfer.R
import com.momani.smarttransfer.adb.DeviceInfo

private const val REPO = "https://github.com/belalmomani/MomaniSmartTransfer"

/** The text of a problem report: versions and models only. No serial numbers, addresses or installed-app lists. */
fun buildReport(context: Context, tv: DeviceInfo?): String {
    val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    return buildString {
        appendLine("App: Momani Smart Transfer $version")
        appendLine("Phone: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("TV: " + (tv?.let { "${it.title}, Android ${it.androidVersion} (API ${it.sdk})" } ?: "not connected"))
        appendLine()
        appendLine("What happened:")
        appendLine()
    }
}

/** Shows exactly what would be sent, then opens a prefilled GitHub issue in the browser. Nothing is sent by the app itself. */
@Composable
fun ReportDialog(vm: MainViewModel) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val clipboard = LocalClipboardManager.current
    val text = remember(vm.info) { buildReport(context, vm.info) }
    AlertDialog(
        onDismissRequest = vm::closeReport,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text(stringResource(R.string.report_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.report_hint), style = MaterialTheme.typography.bodyMedium)
                Text(text, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            PrimaryButton(stringResource(R.string.report_open), {
                uri.openUri("$REPO/issues/new?title=" + Uri.encode("Problem report") + "&body=" + Uri.encode(text))
                vm.closeReport()
            })
        },
        dismissButton = {
            TextButton(onClick = { clipboard.setText(AnnotatedString(text)) }) { Text(stringResource(R.string.report_copy)) }
        },
    )
}
