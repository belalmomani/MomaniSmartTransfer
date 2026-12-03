package com.momani.smarttransfer

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.momani.smarttransfer.ui.App
import com.momani.smarttransfer.ui.MainViewModel

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    private val localNetwork = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.localNetworkGranted = granted
        if (granted) vm.startScan()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        vm.localNetworkGranted = hasLocalNetwork()
        setContent { App(vm, onRequestLocalNetwork = { localNetwork.launch(LOCAL_NETWORK) }) }
        if (vm.localNetworkGranted) vm.startScan() else localNetwork.launch(LOCAL_NETWORK)
    }

    /** Android 17+ blocks LAN access and mDNS until this permission is granted; older versions don't have it. */
    private fun hasLocalNetwork() =
        Build.VERSION.SDK_INT < 37 ||
            ContextCompat.checkSelfPermission(this, LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED

    private companion object {
        const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
    }
}
