// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File

class MainActivity : ComponentActivity() {
    private val usb: UsbManager by lazy { getSystemService(UsbManager::class.java) }

    private val permissionResult = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                ProbeService.start(context, isFake = false)
            } else {
                Probe.update { it.copy(phase = Phase.DENIED) }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        ContextCompat.registerReceiver(
            this, permissionResult, IntentFilter(ACTION_PERMISSION), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        setContent {
            val state by Probe.state.collectAsState()
            ProbeScreen(
                state = state,
                onStart = ::startUsb,
                onStartFake = if (FakeCarLink.IS_AVAILABLE) ({ ProbeService.start(this, isFake = true) }) else null,
                onStop = { ProbeService.stop(this) },
                onShare = ::share,
            )
        }
        if (savedInstanceState == null) startIfPluggedIn(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        startIfPluggedIn(intent)
    }

    override fun onDestroy() {
        unregisterReceiver(permissionResult)
        super.onDestroy()
    }

    private fun startIfPluggedIn(intent: Intent) {
        if (intent.action == UsbManager.ACTION_USB_ACCESSORY_ATTACHED) startUsb()
    }

    private fun startUsb() {
        val accessory = usb.accessoryList?.firstOrNull()
        if (accessory == null) {
            Probe.update { it.copy(phase = Phase.NO_CAR) }
            return
        }
        if (usb.hasPermission(accessory)) {
            ProbeService.start(this, isFake = false)
            return
        }
        // Mutable because Android adds the answer to the intent.
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val answer = PendingIntent.getBroadcast(this, 0, Intent(ACTION_PERMISSION).setPackage(packageName), flags)
        usb.requestPermission(accessory, answer)
    }

    private fun share(journal: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.journals", journal)
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(send, getString(R.string.share)))
    }

    private companion object {
        const val ACTION_PERMISSION = "io.github.corentingc.openspin.USB_PERMISSION"
    }
}
