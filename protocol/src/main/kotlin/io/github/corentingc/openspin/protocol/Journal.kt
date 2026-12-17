// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin.protocol

import java.io.Closeable
import java.io.Writer
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Session record, one JSON object per line. Safe to share by construction: personal data is masked
 * before it is written, never afterwards. See docs/privacy.md.
 */
class Journal(
    private val output: Writer,
    private val clock: () -> Long = System::currentTimeMillis,
) : Closeable {
    private val startedAt = clock()
    private var isClosed = false
    private var keepAlives = 0

    fun received(packet: Packet) = packet("in", packet)

    fun sent(packet: Packet) = packet("out", packet)

    /** Free-form milestone. [details] must not hold personal data: they are written as they are. */
    fun note(kind: String, vararg details: Pair<String, Any?>) = line {
        put("kind", kind)
        for ((key, value) in details) {
            when (value) {
                is Number -> put(key, value)
                is Boolean -> put(key, value)
                else -> put(key, value?.toString())
            }
        }
    }

    private fun packet(direction: String, packet: Packet) {
        val isKeepAlive = packet.type == MessageType.PING || packet.type == MessageType.PONG
        if (isKeepAlive && ++keepAlives > MAX_KEEP_ALIVES) return
        writePacket(direction, packet)
    }

    private fun writePacket(direction: String, packet: Packet) = line {
        put("dir", direction)
        put("type", packet.type)
        put("name", MessageType.nameOf(packet.type))
        put("len", packet.payload.size)
        if (packet.metadata != 0) put("meta", packet.metadata)
        when (packet.type) {
            MessageType.VEHICLE_DATA -> put("masked", "vehicle data")
            MessageType.FRAME -> Unit
            else -> put("hex", hex(packet.payload))
        }
    }

    @Synchronized
    private fun line(content: JsonObjectBuilder.() -> Unit) {
        if (isClosed) return
        val entry = buildJsonObject {
            put("ms", clock() - startedAt)
            content()
        }
        output.write(entry.toString())
        output.write("\n")
        output.flush() // The cable gets pulled without warning.
    }

    @Synchronized
    override fun close() {
        isClosed = true
        output.close()
    }

    companion object {
        /** Two pings a second would bury the interesting lines. */
        private const val MAX_KEEP_ALIVES = 10
        private const val MAX_LOGGED_BYTES = 512

        /** Shortest readable run treated as text; every known identifier is longer. */
        private const val MIN_TEXT_RUN = 6
        private const val MASK = '*'.code.toByte()

        internal fun hex(payload: ByteArray): String {
            val masked = maskText(payload)
            val shown = masked.take(MAX_LOGGED_BYTES).joinToString("") { "%02x".format(it) }
            return if (masked.size > MAX_LOGGED_BYTES) "$shown…" else shown
        }

        /** Replaces readable text (VIN, names, addresses) with asterisks, keeping its length. */
        internal fun maskText(payload: ByteArray): ByteArray {
            val result = payload.copyOf()
            var start = 0
            for (index in 0..payload.size) {
                val isText = index < payload.size && payload[index] in 0x20..0x7E
                if (isText) continue
                if (index - start >= MIN_TEXT_RUN) result.fill(MASK, start, index)
                start = index + 1
            }
            return result
        }
    }
}
