// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin.protocol

import java.io.EOFException
import java.io.IOException
import java.io.InputStream

/** The byte stream can no longer be trusted: the framing has no marker to resynchronise on. */
class ProtocolException(message: String) : IOException(message)

/** One mySPIN message. See docs/protocol.md, "Framing". */
class Packet(val type: Int, val payload: ByteArray = ByteArray(0), val metadata: Int = 0) {

    fun encode(): ByteArray = PayloadWriter()
        .u8(type)
        .i32(metadata)
        .i32(payload.size)
        .bytes(payload)
        .toByteArray()

    override fun toString(): String = "${MessageType.nameOf(type)}($type), ${payload.size} bytes"

    companion object {
        const val HEADER_SIZE = 9

        /** Sanity bound: a larger length means we lost the framing. */
        const val MAX_PAYLOAD = 8 * 1024 * 1024

        /** Next packet, or null when the stream ends cleanly between two packets. */
        fun read(input: InputStream): Packet? {
            val type = input.read()
            if (type < 0) return null
            val header = PayloadReader(readExactly(input, HEADER_SIZE - 1))
            val metadata = header.i32()
            val length = header.i32()
            if (length !in 0..MAX_PAYLOAD) {
                throw ProtocolException("message type $type announces an impossible length ($length)")
            }
            return Packet(type, readExactly(input, length), metadata)
        }

        private fun readExactly(input: InputStream, size: Int): ByteArray {
            val buffer = ByteArray(size)
            var filled = 0
            while (filled < size) {
                val count = input.read(buffer, filled, size - filled)
                if (count < 0) throw EOFException("stream cut after $filled of $size bytes")
                filled += count
            }
            return buffer
        }
    }
}
