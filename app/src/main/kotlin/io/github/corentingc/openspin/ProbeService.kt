// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.corentingc.openspin.protocol.CarSession
import io.github.corentingc.openspin.protocol.Journal
import io.github.corentingc.openspin.protocol.ProtocolEvent
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

/** Owns the link for the length of one session, so that the probe survives a locked phone. */
class ProbeService : Service() {
    private var link: CarLink? = null
    private var session: CarSession? = null
    private var journal: Journal? = null
    @Volatile private var pattern: TestPattern? = null
    private var isStarted = false

    private val unplugged = object : BroadcastReceiver() {
        // A blocked USB read does not notice the unplugging on every phone; this broadcast does.
        override fun onReceive(context: Context, intent: Intent) = end(null)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(
            this, unplugged, IntentFilter(UsbManager.ACTION_USB_ACCESSORY_DETACHED), ContextCompat.RECEIVER_EXPORTED,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            end(null)
            return START_NOT_STICKY
        }
        if (isStarted) return START_NOT_STICKY
        isStarted = true
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(), serviceType())
        } catch (refused: SecurityException) {
            // Android 14+ refuses this service type when the accessory vanished in the meantime.
            end(refused)
            return START_NOT_STICKY
        }
        val isFake = intent?.getBooleanExtra(EXTRA_FAKE, false) == true
        thread(name = "openspin-connect") { connect(isFake) }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        unregisterReceiver(unplugged)
        end(null)
        super.onDestroy()
    }

    private fun connect(isFake: Boolean) {
        val file = newJournalFile()
        val record = Journal(file.bufferedWriter())
        journal = record
        Probe.update { ProbeState(phase = Phase.TALKING, journal = file) }
        record.note(
            "app",
            "version" to packageManager.getPackageInfo(packageName, 0).versionName,
            "android" to Build.VERSION.SDK_INT,
            "phone" to "${Build.MANUFACTURER} ${Build.MODEL}",
        )
        try {
            talk(if (isFake) FakeCarLink.open() else openUsb(), record)
        } catch (failure: IOException) {
            end(failure)
        }
    }

    @Synchronized
    private fun talk(opened: CarLink, record: Journal) {
        if (journal !== record) {
            // Stopped while the link was opening.
            opened.close()
            return
        }
        link = opened
        record.note("link", "accessory" to opened.name)
        Probe.update { it.copy(accessory = opened.name) }
        val pattern = TestPattern(this) { step -> record.note("step", "name" to step.name) }
        this.pattern = pattern
        session = CarSession(opened.input, opened.output, record, pattern, SessionListener(record)).also { it.start() }
    }

    private fun openUsb(): CarLink {
        val usb = getSystemService(UsbManager::class.java)
        val accessory = usb.accessoryList?.firstOrNull() ?: throw IOException("the car is no longer connected")
        return CarLink.overUsb(usb, accessory)
    }

    private inner class SessionListener(private val record: Journal) : CarSession.Listener {
        override fun onEvent(event: ProtocolEvent) {
            when (event) {
                is ProtocolEvent.VersionReceived -> {
                    record.note("version", "value" to event.version)
                    Probe.update { it.copy(version = event.version.toString()) }
                }
                is ProtocolEvent.ScreenReceived -> {
                    val size = "${event.screen.width} × ${event.screen.height}"
                    record.note(
                        "screen",
                        "width" to event.screen.width,
                        "height" to event.screen.height,
                        "pixelFormat" to event.screen.pixelFormat,
                        "compression" to event.screen.preferredCompression,
                        "capabilities" to event.screen.compressionCapabilities,
                    )
                    Probe.update { it.copy(screen = size) }
                }
                is ProtocolEvent.Warning -> {
                    record.note("warning", "message" to event.message)
                    Probe.update { it.copy(warning = event.message) }
                }
                is ProtocolEvent.Touch -> {
                    pattern?.touchAt(event.x, event.y)
                    Probe.update { it.copy(touches = it.touches + 1, lastTouch = "${event.x}, ${event.y}") }
                }
                is ProtocolEvent.Unhandled -> Probe.update { it.copy(unknownMessages = it.unknownMessages + 1) }
                ProtocolEvent.Ready -> record.note("ready")
                ProtocolEvent.FrameRequested -> Unit
            }
        }

        override fun onFrameSent(count: Int) = Probe.update { it.copy(phase = Phase.RUNNING, framesSent = count) }

        override fun onClosed(error: Throwable?) = end(error)
    }

    /** Safe to call several times and from any thread: the first call wins. */
    @Synchronized
    private fun end(error: Throwable?) {
        val record = journal
        journal = null
        session?.close()
        session = null
        link?.close()
        link = null
        if (record != null) {
            error?.let { record.note("error", "message" to "${it.javaClass.simpleName}: ${it.message}") }
            record.close()
        }
        if (record != null || error != null) {
            Probe.update { it.copy(phase = Phase.ENDED, error = error?.let { cause -> cause.message ?: cause.javaClass.simpleName }) }
        }
        stopSelf()
    }

    private fun newJournalFile(): File {
        val folder = File(filesDir, JOURNAL_FOLDER).apply { mkdirs() }
        folder.listFiles().orEmpty().sortedDescending().drop(MAX_JOURNALS - 1).forEach(File::delete)
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date())
        return File(folder, "openspin-$stamp.jsonl")
    }

    private fun serviceType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE else 0

    private fun notification(): Notification {
        val channel = NotificationChannel(CHANNEL, getString(R.string.notification), NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_screen)
            .setContentTitle(getString(R.string.notification))
            .setOngoing(true)
            .build()
    }

    companion object {
        const val JOURNAL_FOLDER = "journals"
        private const val ACTION_STOP = "io.github.corentingc.openspin.STOP"
        private const val EXTRA_FAKE = "fake"
        private const val CHANNEL = "session"
        private const val NOTIFICATION_ID = 1
        private const val MAX_JOURNALS = 10

        fun start(context: Context, isFake: Boolean) {
            val intent = Intent(context, ProbeService::class.java).putExtra(EXTRA_FAKE, isFake)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, ProbeService::class.java).setAction(ACTION_STOP))
        }
    }
}
