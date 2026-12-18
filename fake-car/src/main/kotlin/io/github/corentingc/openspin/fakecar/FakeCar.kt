// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin.fakecar

import io.github.corentingc.openspin.protocol.MessageType
import io.github.corentingc.openspin.protocol.Packet
import io.github.corentingc.openspin.protocol.PayloadReader
import io.github.corentingc.openspin.protocol.PayloadWriter
import java.io.BufferedInputStream
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

enum class Scenario {
    /** Handshake, then frames until the limit. */
    NORMAL,

    /** Announces a version nobody supports. */
    UNKNOWN_VERSION,

    /** Cuts the link in the middle of a message. */
    TRUNCATED,

    /** Opens the link and never speaks. */
    SILENT,

    /** Unplugs after the third frame. */
    UNPLUG,

    /** Mixes undocumented messages with the frames. */
    UNKNOWN_MESSAGES,

    /** Taps between frames, in the layout an A110 uses. */
    TOUCH,
}

/** Car side of the dialogue, as prior art describes it. It proves our phone side, not a real car. */
class FakeCar(
    input: InputStream,
    private val output: OutputStream,
    private val scenario: Scenario = Scenario.NORMAL,
    private val width: Int = 800,
    private val height: Int = 480,
    private val onFrame: (index: Int, jpeg: ByteArray) -> Unit = { _, _ -> },
) : Closeable {
    private val input = BufferedInputStream(input)

    /** Plays the scenario and returns the number of frames received. */
    fun run(maxFrames: Int): Int {
        if (scenario == Scenario.SILENT) return drain()
        val major = if (scenario == Scenario.UNKNOWN_VERSION) 9 else 1
        send(MessageType.CLIENT_VERSION, PayloadWriter().u16(major).u16(2).u16(0))
        if (scenario == Scenario.UNKNOWN_VERSION) return drain()
        expect(MessageType.VERSION_ACK)
        if (scenario == Scenario.TRUNCATED) {
            output.write(byteArrayOf(MessageType.CLIENT_INIT.toByte(), 0, 0, 0, 0, 50, 0, 0, 0, 1))
            output.flush()
            return 0
        }
        send(MessageType.CLIENT_INIT, screenDescription())
        expect(MessageType.CLIENT_INIT_ACK)
        expect(MessageType.SERVER_INIT)
        expect(MessageType.SERVER_READY)
        send(MessageType.CLIENT_READY, PayloadWriter().u8(1))
        return requestFrames(if (scenario == Scenario.UNPLUG) 3 else maxFrames)
    }

    override fun close() = output.close()

    private fun requestFrames(count: Int): Int {
        for (index in 1..count) {
            if (scenario == Scenario.UNKNOWN_MESSAGES) {
                send(UNDOCUMENTED_TYPE, PayloadWriter().u8(1).u16(index * 10).u16(index * 5))
            }
            if (scenario == Scenario.TOUCH) {
                for (action in listOf(1, 2)) {
                    send(MessageType.TOUCH, PayloadWriter().u8(1).u8(action).u16(index * 10).u16(index * 5).i32(0))
                }
            }
            send(MessageType.FRAME_REQUEST, PayloadWriter().u16(0).u16(0).u16(width).u16(height).u8(1))
            onFrame(index, jpegOf(expect(MessageType.FRAME)))
        }
        return count
    }

    private fun jpegOf(frame: Packet): ByteArray {
        val reader = PayloadReader(frame.payload)
        reader.bytes(FRAME_HEADER_BEFORE_SIZE)
        return reader.bytes(reader.i32())
    }

    private fun screenDescription() = PayloadWriter()
        .string("FakeCar").u16(width).u16(height).u16(152).u16(91).i32(0)
        .u8(2).u8(1).i32(1).u8(80).i32(1)
        .u8(0).u8(0)

    /** Skips everything else: the phone pings and sends its time whenever it likes. */
    private fun expect(type: Int): Packet {
        while (true) {
            val packet = Packet.read(input)
                ?: throw IOException("phone left while ${MessageType.nameOf(type)} was expected")
            if (packet.type == type) return packet
        }
    }

    private fun drain(): Int {
        var packet = Packet.read(input)
        while (packet != null) packet = Packet.read(input)
        return 0
    }

    private fun send(type: Int, payload: PayloadWriter) {
        output.write(Packet(type, payload.toByteArray()).encode())
        output.flush()
    }

    companion object {
        const val UNDOCUMENTED_TYPE = 99

        /** `1 | x y w h (u16) | format endianness | compression i32 | level | 100 100`. */
        private const val FRAME_HEADER_BEFORE_SIZE = 18
    }
}
