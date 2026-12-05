package com.momani.smarttransfer.tvime

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.util.Base64

/**
 * A keyboard with no screen. It is installed on the TV together with this app and switched on only while the
 * phone is typing: the phone sends text (Base64, so Arabic and emoji survive the shell) in a broadcast and this
 * service commits it into the focused field. The broadcast is ordered, so the phone learns whether it worked.
 */
class TvTextIme : InputMethodService() {

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val connection = currentInputConnection
            if (connection == null) {
                if (isOrderedBroadcast) setResult(Activity.RESULT_CANCELED, "NOFIELD", null)
                return
            }
            when (intent.action) {
                ACTION_TEXT -> {
                    val text = runCatching {
                        String(Base64.decode(intent.getStringExtra(EXTRA_MSG).orEmpty(), Base64.DEFAULT), Charsets.UTF_8)
                    }.getOrDefault("")
                    connection.commitText(text, 1)
                    if (isOrderedBroadcast) setResult(Activity.RESULT_OK, "OK", null)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter(ACTION_TEXT)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        else registerReceiver(receiver, filter)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(receiver) }
        super.onDestroy()
    }

    /** No keyboard screen at all. */
    override fun onEvaluateInputViewShown(): Boolean = false

    companion object {
        const val ACTION_TEXT = "com.momani.smarttransfer.tvime.TEXT"
        const val EXTRA_MSG = "msg"
    }
}
