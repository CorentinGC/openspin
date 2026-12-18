// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin.protocol

/** Protocol version announced by the car. */
data class CarVersion(val major: Int, val minor: Int, val build: Int) {
    val isV2: Boolean get() = major == 2

    /** The ready exchange (types 17 and 18) only exists from 1.2. */
    val hasReadyExchange: Boolean get() = isV2 || minor >= 2

    override fun toString(): String = "$major.$minor.$build"
}

/** Projection area described by the car. */
data class CarScreen(
    val name: String,
    val width: Int,
    val height: Int,
    val physicalWidth: Int,
    val physicalHeight: Int,
    val pixelFormat: Int,
    val pixelEndianness: Int,
    val preferredCompression: Int,
    val compressionLevel: Int,
    val compressionCapabilities: Int,
) {
    val acceptsJpeg: Boolean
        get() = preferredCompression == PhoneProtocol.COMPRESSION_JPEG ||
            compressionCapabilities and PhoneProtocol.COMPRESSION_JPEG != 0 ||
            (preferredCompression == 0 && compressionCapabilities == 0)
}

enum class TouchAction(val code: Int) {
    DOWN(1), UP(2), MOVE(3);

    companion object {
        fun of(code: Int): TouchAction? = entries.firstOrNull { it.code == code }
    }
}

sealed interface ProtocolEvent {
    data class VersionReceived(val version: CarVersion) : ProtocolEvent
    data class ScreenReceived(val screen: CarScreen) : ProtocolEvent
    data object Ready : ProtocolEvent
    data object FrameRequested : ProtocolEvent

    /** Something unexpected that does not end the session. */
    data class Warning(val message: String) : ProtocolEvent

    /** A finger on the car screen, in pixels of the screen the car described. */
    data class Touch(val action: TouchAction, val x: Int, val y: Int) : ProtocolEvent

    /** A message nobody has documented yet. */
    data class Unhandled(val packet: Packet) : ProtocolEvent
}

/**
 * Phone side of the mySPIN dialogue, without I/O or threads: feed it every packet the car sends,
 * it answers through [send].
 *
 * It is deliberately tolerant. The goal of the probe is to learn what an unknown car says, so only
 * a message that makes the dialogue impossible throws; everything else becomes an event.
 */
class PhoneProtocol(
    private val send: (Packet) -> Unit,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    var version: CarVersion? = null
        private set
    var screen: CarScreen? = null
        private set
    var isReady = false
        private set
    var isFrameRequested = false
        private set

    private var isCarReady = false

    fun receive(packet: Packet): List<ProtocolEvent> = try {
        dispatch(packet, PayloadReader(packet.payload))
    } catch (malformed: ProtocolException) {
        if (packet.type in ESSENTIAL_TYPES) throw malformed
        listOf(ProtocolEvent.Warning("$packet could not be read: ${malformed.message}"))
    }

    /** Sends [jpeg] as the whole screen. False, sending nothing, when the car has not asked for it. */
    fun sendFrame(jpeg: ByteArray): Boolean {
        val target = screen ?: return false
        if (!isReady || !isFrameRequested) return false
        val writer = PayloadWriter()
        if (isV2) writer.i32(0)
        writer.u8(1)
            .u16(0).u16(0).u16(target.width).u16(target.height)
            .u8(target.pixelFormat).u8(target.pixelEndianness)
            .i32(COMPRESSION_JPEG)
            .u8(target.compressionLevel)
            .u8(100).u8(100)
            .i32(jpeg.size)
            .bytes(jpeg)
        isFrameRequested = false
        reply(MessageType.FRAME, writer)
        return true
    }

    /** The genuine phone app pings from the moment the link opens, before any handshake. */
    fun ping() = reply(MessageType.PING, PayloadWriter().i32(0))

    private val isV2: Boolean get() = version?.isV2 == true

    private fun dispatch(packet: Packet, reader: PayloadReader): List<ProtocolEvent> = when (packet.type) {
        MessageType.CLIENT_VERSION -> onVersion(reader)
        MessageType.CLIENT_INIT -> onInit(reader)
        MessageType.CLIENT_READY -> onCarReady(reader)
        MessageType.SET_PIXEL_FORMAT -> onPixelFormat(reader)
        MessageType.SET_COMPRESSION -> onCompression(reader)
        MessageType.FRAME_REQUEST -> onFrameRequest()
        MessageType.TOUCH -> onTouch(packet, reader)
        MessageType.PING -> {
            reply(MessageType.PONG, PayloadWriter().i32(reader.i32()))
            emptyList()
        }
        MessageType.PONG,
        MessageType.CLIENT_STATE,
        MessageType.VOICE_SUPPORT,
        MessageType.LANGUAGE,
        MessageType.VEHICLE_DATA,
        MessageType.V2_INIT_EXTRA -> emptyList()
        else -> listOf(ProtocolEvent.Unhandled(packet))
    }

    /** Layout confirmed on an Alpine A110 with one finger: count, then action, x, y and an i32 per finger. */
    private fun onTouch(packet: Packet, reader: PayloadReader): List<ProtocolEvent> {
        val fingers = reader.u8()
        val action = TouchAction.of(reader.u8())
        val x = reader.u16()
        val y = reader.u16()
        if (fingers != 1 || action == null) return listOf(ProtocolEvent.Unhandled(packet))
        return listOf(ProtocolEvent.Touch(action, x, y))
    }

    private fun onVersion(reader: PayloadReader): List<ProtocolEvent> {
        val announced = CarVersion(reader.u16(), reader.u16(), reader.u16())
        if (announced.major !in 1..2) throw ProtocolException("mySPIN version $announced is not supported")
        version = announced
        acknowledge(MessageType.VERSION_ACK)
        val events = listOf(ProtocolEvent.VersionReceived(announced))
        val isDocumented = if (announced.isV2) announced.minor == 0 else announced.minor <= 2
        if (isDocumented) return events
        return events + ProtocolEvent.Warning("version $announced is newer than the documented ones")
    }

    private fun onInit(reader: PayloadReader): List<ProtocolEvent> {
        val current = version ?: throw ProtocolException("the car described its screen before its version")
        val described = readScreen(reader)
        screen = described
        acknowledge(MessageType.CLIENT_INIT_ACK)
        reply(MessageType.SERVER_INIT, serverInit(current))
        if (current.hasReadyExchange) acknowledge(MessageType.SERVER_READY) else isCarReady = true
        val events = mutableListOf<ProtocolEvent>(ProtocolEvent.ScreenReceived(described))
        if (!described.acceptsJpeg) {
            events += ProtocolEvent.Warning(
                "the car prefers compression ${described.preferredCompression} " +
                    "(capabilities ${described.compressionCapabilities}); sending JPEG anyway",
            )
        }
        return events + readyIfBothSides()
    }

    private fun onCarReady(reader: PayloadReader): List<ProtocolEvent> {
        if (reader.u8() != 1) throw ProtocolException("the car refused the initialisation")
        isCarReady = true
        return readyIfBothSides()
    }

    private fun onPixelFormat(reader: PayloadReader): List<ProtocolEvent> {
        val format = reader.u8()
        val endianness = reader.u8()
        val level = reader.u8()
        screen = screen?.copy(pixelFormat = format, pixelEndianness = endianness, compressionLevel = level)
        acknowledge(MessageType.SET_PIXEL_FORMAT_ACK)
        return emptyList()
    }

    private fun onCompression(reader: PayloadReader): List<ProtocolEvent> {
        val compression = reader.i32()
        acknowledge(MessageType.SET_COMPRESSION_ACK)
        if (compression == COMPRESSION_JPEG) return emptyList()
        return listOf(ProtocolEvent.Warning("the car asked for compression $compression; sending JPEG anyway"))
    }

    private fun onFrameRequest(): List<ProtocolEvent> {
        if (isFrameRequested) return emptyList()
        isFrameRequested = true
        return listOf(ProtocolEvent.FrameRequested)
    }

    private fun readyIfBothSides(): List<ProtocolEvent> {
        val current = version ?: return emptyList()
        if (isReady || !isCarReady || screen == null) return emptyList()
        isReady = true
        if (current.hasReadyExchange) {
            reply(MessageType.PHONE_TIME, PayloadWriter().u8(2).u16(4).u16(8).i64(clock()))
        }
        // Both pairs come from prior art: they announce that the phone has a picture to show.
        for ((first, second) in listOf(2 to 0, 4 to 1)) {
            val writer = PayloadWriter().u8(first).u8(second)
            if (isV2) writer.i32(0)
            reply(MessageType.SERVER_STATE, writer)
        }
        return listOf(ProtocolEvent.Ready)
    }

    private fun serverInit(current: CarVersion): PayloadWriter {
        val writer = PayloadWriter()
        if (current.isV2) return writer.u8(1).u8(1).i32(14).string(PLATFORM).string("")
        writer.string(SERVER_NAME).u8(1).u8(1).u8(1)
        return when (current.minor) {
            0 -> writer.i32(1)
            1 -> writer.i32(2).string(PLATFORM)
            else -> writer.i32(6).string(PLATFORM).string("")
        }
    }

    private fun readScreen(reader: PayloadReader): CarScreen {
        val name = reader.string()
        val width = reader.u16()
        val height = reader.u16()
        val physicalWidth = reader.u16()
        val physicalHeight = reader.u16()
        reader.i32() // Unknown field.
        if (width !in 1..MAX_SIDE || height !in 1..MAX_SIDE) {
            throw ProtocolException("impossible screen size ${width}x$height")
        }
        return CarScreen(
            name = name,
            width = width,
            height = height,
            physicalWidth = physicalWidth,
            physicalHeight = physicalHeight,
            pixelFormat = reader.u8(),
            pixelEndianness = reader.u8(),
            preferredCompression = reader.i32(),
            compressionLevel = reader.u8(),
            compressionCapabilities = reader.i32(),
        )
    }

    private fun acknowledge(type: Int) = reply(type, PayloadWriter().u8(1))

    private fun reply(type: Int, writer: PayloadWriter) = send(Packet(type, writer.toByteArray()))

    companion object {
        const val COMPRESSION_JPEG = 1
        private const val SERVER_NAME = "mySPIN Android Server"
        private const val PLATFORM = "Android"
        private const val MAX_SIDE = 4096
        private val ESSENTIAL_TYPES =
            setOf(MessageType.CLIENT_VERSION, MessageType.CLIENT_INIT, MessageType.CLIENT_READY)
    }
}
