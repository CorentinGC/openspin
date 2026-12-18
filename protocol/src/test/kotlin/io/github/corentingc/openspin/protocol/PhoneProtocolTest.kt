// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneProtocolTest {
    private val sent = mutableListOf<Packet>()
    private val protocol = PhoneProtocol(send = { sent += it }, clock = { 1_700_000_000_000L })

    private fun car(type: Int, payload: PayloadWriter = PayloadWriter()) =
        protocol.receive(Packet(type, payload.toByteArray()))

    private fun version(major: Int, minor: Int) =
        car(MessageType.CLIENT_VERSION, PayloadWriter().u16(major).u16(minor).u16(7))

    private fun init(compression: Int = 1, capabilities: Int = 1) = car(
        MessageType.CLIENT_INIT,
        PayloadWriter().string("HU").u16(800).u16(480).u16(152).u16(91).i32(0)
            .u8(2).u8(1).i32(compression).u8(80).i32(capabilities).u8(0).u8(0),
    )

    private fun carReady(value: Int = 1) = car(MessageType.CLIENT_READY, PayloadWriter().u8(value))

    private fun sentTypes() = sent.map { it.type }

    @Test
    fun `1_2 handshake reaches ready`() {
        assertEquals(listOf(ProtocolEvent.VersionReceived(CarVersion(1, 2, 7))), version(1, 2))
        val screen = (init().single() as ProtocolEvent.ScreenReceived).screen
        assertEquals(800 to 480, screen.width to screen.height)
        assertFalse(protocol.isReady)
        assertEquals(listOf(ProtocolEvent.Ready), carReady())
        assertEquals(listOf(2, 12, 14, 18, 68, 36, 36), sentTypes())
    }

    @Test
    fun `server init length matches the genuine app for each 1_x version`() {
        for ((minor, length) in listOf(0 to 0x1F, 1 to 0x29, 2 to 0x2C)) {
            val packets = mutableListOf<Packet>()
            val session = PhoneProtocol(send = { packets += it })
            session.receive(Packet(1, PayloadWriter().u16(1).u16(minor).u16(0).toByteArray()))
            session.receive(
                Packet(
                    11,
                    PayloadWriter().string("HU").u16(800).u16(480).u16(0).u16(0).i32(0)
                        .u8(2).u8(1).i32(1).u8(80).i32(1).toByteArray(),
                ),
            )
            assertEquals("1.$minor", length, packets.first { it.type == MessageType.SERVER_INIT }.payload.size)
            assertEquals("1.$minor", minor < 2, session.isReady)
        }
    }

    @Test
    fun `car may be ready before describing its screen`() {
        version(2, 0)
        assertTrue(carReady().isEmpty())
        assertTrue(ProtocolEvent.Ready in init())
    }

    @Test
    fun `one request gets exactly one frame`() {
        version(1, 2); init(); carReady(); sent.clear()
        val jpeg = byteArrayOf(1, 2, 3)
        assertFalse(protocol.sendFrame(jpeg))
        assertEquals(listOf(ProtocolEvent.FrameRequested), car(MessageType.FRAME_REQUEST))
        assertTrue(car(MessageType.FRAME_REQUEST).isEmpty())
        assertTrue(protocol.sendFrame(jpeg))
        assertFalse(protocol.sendFrame(jpeg))
        val expected = PayloadWriter().u8(1).u16(0).u16(0).u16(800).u16(480).u8(2).u8(1)
            .i32(1).u8(80).u8(100).u8(100).i32(3).bytes(jpeg).toByteArray()
        assertArrayEquals(expected, sent.single().payload)
    }

    @Test
    fun `unknown and malformed messages never end the session`() {
        version(1, 2); init(); carReady()
        assertTrue(car(99, PayloadWriter().i32(5)).single() is ProtocolEvent.Unhandled)
        assertTrue(car(MessageType.SET_COMPRESSION).single() is ProtocolEvent.Warning)
        assertTrue(protocol.isReady)
    }

    @Test
    fun `touch is decoded as recorded on an A110, other shapes stay unhandled`() {
        version(1, 1); init()
        fun touch(fingers: Int, action: Int, x: Int, y: Int) =
            car(MessageType.TOUCH, PayloadWriter().u8(fingers).u8(action).u16(x).u16(y).i32(0)).single()
        assertEquals(ProtocolEvent.Touch(TouchAction.DOWN, 60, 73), touch(1, 1, 60, 73))
        assertEquals(ProtocolEvent.Touch(TouchAction.UP, 60, 73), touch(1, 2, 60, 73))
        assertEquals(ProtocolEvent.Touch(TouchAction.MOVE, 676, 75), touch(1, 3, 676, 75))
        assertTrue(touch(2, 1, 1, 1) is ProtocolEvent.Unhandled)
        assertTrue(touch(1, 9, 1, 1) is ProtocolEvent.Unhandled)
        assertTrue(sent.none { it.type == MessageType.TOUCH })
    }

    @Test
    fun `newer minor version and other compression only warn`() {
        assertTrue(version(1, 9).last() is ProtocolEvent.Warning)
        assertTrue(init(compression = 2, capabilities = 2).any { it is ProtocolEvent.Warning })
        assertEquals(listOf(ProtocolEvent.Ready), carReady())
    }

    @Test
    fun `impossible dialogue is an error`() {
        assertThrows(ProtocolException::class.java) { version(7, 0) }
        assertThrows(ProtocolException::class.java) { init() }
        version(1, 2)
        assertThrows(ProtocolException::class.java) { carReady(0) }
    }

    @Test
    fun `ping is echoed`() {
        car(MessageType.PING, PayloadWriter().i32(42))
        assertEquals(MessageType.PONG, sent.single().type)
        assertEquals(42, PayloadReader(sent.single().payload).i32())
    }
}
