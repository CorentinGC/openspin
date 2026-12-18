// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin.fakecar

import io.github.corentingc.openspin.protocol.CarSession
import io.github.corentingc.openspin.protocol.Journal
import io.github.corentingc.openspin.protocol.ProtocolEvent
import io.github.corentingc.openspin.protocol.TouchAction
import io.github.corentingc.openspin.protocol.ProtocolException
import java.io.EOFException
import java.io.IOException
import java.io.StringWriter
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The real phone session against the fake car, over a local socket. */
class EndToEndTest {
    private val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 42, 0xFF.toByte(), 0xD9.toByte())
    private val events = CopyOnWriteArrayList<ProtocolEvent>()
    private val frames = CopyOnWriteArrayList<ByteArray>()
    private val journal = StringWriter()
    private val closed = CountDownLatch(1)

    @Volatile private var failure: Throwable? = null

    private val listener = object : CarSession.Listener {
        override fun onEvent(event: ProtocolEvent) { events += event }
        override fun onClosed(error: Throwable?) {
            failure = error
            closed.countDown()
        }
    }

    private fun play(scenario: Scenario, maxFrames: Int = 5) {
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            val phone = Socket(server.inetAddress, server.localPort)
            val carSide = server.accept()
            CarSession(phone.getInputStream(), phone.getOutputStream(), Journal(journal), { _, _ -> jpeg }, listener).start()
            thread(isDaemon = true) {
                carSide.use {
                    try {
                        FakeCar(it.getInputStream(), it.getOutputStream(), scenario) { _, frame -> frames += frame }.run(maxFrames)
                    } catch (_: IOException) {
                        // The phone hung up first; the assertions below say whether it should have.
                    }
                }
            }
            assertTrue("session never closed", closed.await(10, TimeUnit.SECONDS))
            phone.close()
        }
    }

    @Test
    fun `normal session delivers every frame intact`() {
        play(Scenario.NORMAL)
        assertEquals(5, frames.size)
        frames.forEach { assertArrayEquals(jpeg, it) }
        assertTrue(ProtocolEvent.Ready in events)
    }

    @Test
    fun `unplugging ends the session`() {
        play(Scenario.UNPLUG)
        assertEquals(3, frames.size)
    }

    @Test
    fun `touches reach the phone and the summary`() {
        play(Scenario.TOUCH, maxFrames = 2)
        assertEquals(2, frames.size)
        val touches = events.filterIsInstance<ProtocolEvent.Touch>()
        assertEquals(listOf(TouchAction.DOWN, TouchAction.UP, TouchAction.DOWN, TouchAction.UP), touches.map { it.action })
        assertEquals(20 to 10, touches.last().x to touches.last().y)
        val summary = JournalSummary.of(journal.toString().lineSequence())
        assertTrue(summary, "start × 4: down 10,5  up 10,5  down 20,10  up 20,10" in summary)
    }

    @Test
    fun `undocumented messages are reported and summarised without stopping frames`() {
        play(Scenario.UNKNOWN_MESSAGES)
        assertEquals(5, frames.size)
        assertEquals(5, events.count { it is ProtocolEvent.Unhandled })
        val summary = JournalSummary.of(journal.toString().lineSequence())
        assertTrue(summary, "type 99, step start × 5: 010a000500" in summary)
        assertTrue(summary, "car→phone   25 FrameRequest × 5" in summary)
    }

    @Test
    fun `truncated message is an error`() {
        play(Scenario.TRUNCATED)
        assertTrue("$failure", failure is EOFException)
    }

    @Test
    fun `unknown version is refused with its number`() {
        play(Scenario.UNKNOWN_VERSION)
        assertTrue("$failure", failure is ProtocolException && "9.2.0" in failure!!.message!!)
    }

    @Test
    fun `silent car keeps the session open until the user stops it`() {
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            val phone = Socket(server.inetAddress, server.localPort)
            server.accept().use {
                val session = CarSession(phone.getInputStream(), phone.getOutputStream(), Journal(journal), { _, _ -> jpeg }, listener)
                session.start()
                assertTrue("closed on its own", !closed.await(1, TimeUnit.SECONDS))
                session.close()
                assertTrue(closed.await(1, TimeUnit.SECONDS))
                assertNull(failure)
            }
        }
    }
}
