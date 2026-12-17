// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin.protocol

import java.io.StringWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalTest {
    private val output = StringWriter()
    private val journal = Journal(output, clock = { 0L })

    private fun hexOf(text: String) = text.toByteArray().joinToString("") { "%02x".format(it) }

    @Test
    fun `binary payload is kept, readable text is masked`() {
        val readableText = "SECRET-ID-1234"
        journal.received(Packet(99, byteArrayOf(1, 0x40, 0x41, 0) + readableText.toByteArray() + byteArrayOf(2)))
        assertFalse(hexOf(readableText) in output.toString())
        assertTrue("\"hex\":\"01404100${"2a".repeat(readableText.length)}02\"" in output.toString())
    }

    @Test
    fun `vehicle data and frames never reach the journal`() {
        journal.received(Packet(MessageType.VEHICLE_DATA, byteArrayOf(0x11, 0x22)))
        journal.sent(Packet(MessageType.FRAME, byteArrayOf(0x33, 0x44)))
        assertFalse("1122" in output.toString() || "3344" in output.toString())
        assertEquals(2, output.toString().trim().lines().size)
    }

    @Test
    fun `keep-alives do not flood the journal`() {
        repeat(100) { journal.sent(Packet(MessageType.PING, ByteArray(4))) }
        assertEquals(10, output.toString().trim().lines().size)
    }

    @Test
    fun `nothing is written after close`() {
        journal.close()
        journal.note("late")
        assertEquals("", output.toString())
    }
}
