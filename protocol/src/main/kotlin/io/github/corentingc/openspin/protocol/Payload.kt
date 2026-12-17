// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin.protocol

import java.io.ByteArrayOutputStream

/** Sequential little-endian reader over one payload. */
class PayloadReader(private val bytes: ByteArray) {
    private var position = 0

    val remaining: Int get() = bytes.size - position

    fun u8(): Int {
        if (remaining < 1) throw ProtocolException("payload too short at byte $position")
        return bytes[position++].toInt() and 0xFF
    }

    fun u16(): Int = u8() or (u8() shl 8)

    fun i32(): Int = u16() or (u16() shl 16)

    fun bytes(count: Int): ByteArray {
        if (count > remaining) throw ProtocolException("field of $count bytes overruns the payload")
        return bytes.copyOfRange(position, position + count).also { position += count }
    }

    /** `encoding u8 | length u16 | bytes`. 1 is UTF-8; anything else is read as ISO-8859-1. */
    fun string(): String {
        val charset = if (u8() == 1) Charsets.UTF_8 else Charsets.ISO_8859_1
        return String(bytes(u16()), charset)
    }
}

/** Sequential little-endian writer for one payload. */
class PayloadWriter {
    private val out = ByteArrayOutputStream()

    fun u8(value: Int) = apply { out.write(value and 0xFF) }

    fun u16(value: Int) = apply { u8(value).u8(value shr 8) }

    fun i32(value: Int) = apply { u16(value).u16(value shr 16) }

    fun i64(value: Long) = apply { i32(value.toInt()).i32((value shr 32).toInt()) }

    fun bytes(value: ByteArray) = apply { out.write(value, 0, value.size) }

    fun string(value: String) = apply {
        val encoded = value.toByteArray(Charsets.UTF_8)
        u8(1).u16(encoded.size).bytes(encoded)
    }

    fun toByteArray(): ByteArray = out.toByteArray()
}
