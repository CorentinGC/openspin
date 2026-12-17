// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin.protocol

import java.io.BufferedInputStream
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/** Produces the picture to show, as a JPEG of exactly the given size. */
fun interface FrameSource {
    fun render(width: Int, height: Int): ByteArray
}

/**
 * Runs [PhoneProtocol] over an open link, whatever carries the bytes: USB in the car, TCP with
 * fake-car. Callbacks arrive on the session's own threads.
 *
 * On USB, closing the link does not wake a blocked read: the reader is a daemon thread and only
 * ends once the cable is unplugged.
 */
class CarSession(
    input: InputStream,
    private val output: OutputStream,
    private val journal: Journal,
    private val frames: FrameSource,
    private val listener: Listener,
) : Closeable {

    interface Listener {
        fun onEvent(event: ProtocolEvent) {}
        fun onFrameSent(count: Int) {}

        /** Called once. [error] is null when the car or the user ended the session normally. */
        fun onClosed(error: Throwable?) {}
    }

    // An accessory read smaller than one USB transfer drops the rest of it, hence the large buffer.
    private val input = BufferedInputStream(input, USB_TRANSFER_SIZE)
    private val lock = Any()
    private val protocol = PhoneProtocol(send = ::write)
    private val isClosed = AtomicBoolean()
    private val worker = Executors.newSingleThreadScheduledExecutor { task ->
        Thread(task, "openspin-worker").apply { isDaemon = true }
    }
    private var framesSent = 0

    fun start() {
        thread(name = "openspin-reader", isDaemon = true) { finish(runCatching { readAll() }.exceptionOrNull()) }
        worker.scheduleWithFixedDelay(
            { guarded { synchronized(lock) { protocol.ping() } } },
            0, PING_INTERVAL_MS, TimeUnit.MILLISECONDS,
        )
    }

    override fun close() = finish(null)

    private fun readAll() {
        while (!isClosed.get()) {
            val packet = Packet.read(input) ?: return
            journal.received(packet)
            val events = synchronized(lock) { protocol.receive(packet) }
            for (event in events) {
                listener.onEvent(event)
                if (event == ProtocolEvent.FrameRequested) scheduleFrame()
            }
        }
    }

    private fun scheduleFrame() {
        if (isClosed.get()) return
        try {
            worker.schedule({ guarded(::sendFrame) }, FRAME_INTERVAL_MS, TimeUnit.MILLISECONDS)
        } catch (_: RejectedExecutionException) {
            // Closed in the meantime: there is nobody left to send a frame to.
        }
    }

    private fun sendFrame() {
        val screen = synchronized(lock) { protocol.screen } ?: return
        val jpeg = frames.render(screen.width, screen.height)
        val isSent = synchronized(lock) { protocol.sendFrame(jpeg) }
        if (isSent) listener.onFrameSent(++framesSent)
    }

    private fun write(packet: Packet) {
        output.write(packet.encode())
        output.flush()
        journal.sent(packet)
    }

    private fun guarded(action: () -> Unit) {
        if (isClosed.get()) return
        runCatching(action).onFailure(::finish)
    }

    private fun finish(error: Throwable?) {
        if (!isClosed.compareAndSet(false, true)) return
        worker.shutdownNow()
        journal.note("closed", "reason" to (error?.let { "${it.javaClass.simpleName}: ${it.message}" } ?: "normal"))
        try {
            output.close()
        } catch (_: IOException) {
            // The cable is usually gone already.
        }
        listener.onClosed(error)
    }

    companion object {
        const val USB_TRANSFER_SIZE = 16 * 1024
        private const val PING_INTERVAL_MS = 500L
        private const val FRAME_INTERVAL_MS = 66L
    }
}
