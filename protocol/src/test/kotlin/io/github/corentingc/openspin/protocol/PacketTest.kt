// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin.protocol

import java.io.ByteArrayInputStream
import java.io.EOFException
import java.io.InputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class PacketTest {
    private fun stream(vararg bytes: Int): InputStream =
        ByteArrayInputStream(ByteArray(bytes.size) { bytes[it].toByte() })

    @Test
    fun `header is type, metadata, length, little endian`() {
        val encoded = Packet(26, byteArrayOf(7, 8, 9), metadata = 0x01020304).encode()
        assertArrayEquals(byteArrayOf(26, 4, 3, 2, 1, 3, 0, 0, 0, 7, 8, 9), encoded)
    }

    @Test
    fun `packet survives a stream that delivers one byte at a time`() {
        val bytes = Packet(200, ByteArray(40) { it.toByte() }, metadata = -2).encode()
        val drip = object : InputStream() {
            private var index = 0
            override fun read() = if (index < bytes.size) bytes[index++].toInt() and 0xFF else -1
            override fun read(target: ByteArray, offset: Int, length: Int): Int {
                val next = read()
                if (next < 0) return -1
                target[offset] = next.toByte()
                return 1
            }
        }
        val packet = Packet.read(drip)!!
        assertEquals(200, packet.type)
        assertEquals(-2, packet.metadata)
        assertEquals(40, packet.payload.size)
        assertNull(Packet.read(drip))
    }

    @Test
    fun `truncated packet and impossible length are errors`() {
        assertThrows(EOFException::class.java) { Packet.read(stream(1, 0, 0, 0, 0, 5, 0, 0, 0, 1, 2)) }
        assertThrows(ProtocolException::class.java) {
            Packet.read(stream(1, 0, 0, 0, 0, 0xFF, 0xFF, 0xFF, 0xFF))
        }
    }

    @Test
    fun `strings carry their encoding`() {
        assertEquals("été", PayloadReader(PayloadWriter().string("été").toByteArray()).string())
        assertEquals("é", PayloadReader(byteArrayOf(2, 1, 0, 0xE9.toByte())).string())
    }
}
