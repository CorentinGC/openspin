// SPDX-License-Identifier: GPL-3.0-only
package io.github.corentingc.openspin.protocol

/** Message type numbers. "Client" is the car, "server" is the phone. See docs/protocol.md. */
object MessageType {
    const val CLIENT_VERSION = 1
    const val VERSION_ACK = 2
    const val CLIENT_INIT = 11
    const val CLIENT_INIT_ACK = 12
    const val SERVER_INIT = 14
    const val CLIENT_READY = 17
    const val SERVER_READY = 18
    const val SET_PIXEL_FORMAT = 21
    const val SET_PIXEL_FORMAT_ACK = 22
    const val SET_COMPRESSION = 23
    const val SET_COMPRESSION_ACK = 24
    const val FRAME_REQUEST = 25
    const val FRAME = 26
    const val TOUCH = 33
    const val CLIENT_STATE = 35
    const val SERVER_STATE = 36
    const val SUBSCRIBE_VEHICLE_DATA = 54
    const val VEHICLE_DATA = 55
    const val VOICE_SUPPORT = 61
    const val CUSTOM_DATA = 67
    const val PHONE_TIME = 68
    const val LANGUAGE = 69
    const val PING = 128
    const val PONG = 129
    const val V2_INIT_EXTRA = 169

    private val names = mapOf(
        CLIENT_VERSION to "ClientVersion",
        VERSION_ACK to "VersionAck",
        CLIENT_INIT to "ClientInit",
        CLIENT_INIT_ACK to "ClientInitAck",
        SERVER_INIT to "ServerInit",
        CLIENT_READY to "ClientReady",
        SERVER_READY to "ServerReady",
        SET_PIXEL_FORMAT to "SetPixelFormat",
        SET_PIXEL_FORMAT_ACK to "SetPixelFormatAck",
        SET_COMPRESSION to "SetCompression",
        SET_COMPRESSION_ACK to "SetCompressionAck",
        FRAME_REQUEST to "FrameRequest",
        FRAME to "Frame",
        TOUCH to "Touch",
        CLIENT_STATE to "ClientState",
        SERVER_STATE to "ServerState",
        SUBSCRIBE_VEHICLE_DATA to "SubscribeVehicleData",
        VEHICLE_DATA to "VehicleData",
        VOICE_SUPPORT to "VoiceSupport",
        CUSTOM_DATA to "CustomData",
        PHONE_TIME to "PhoneTime",
        LANGUAGE to "Language",
        PING to "Ping",
        PONG to "Pong",
        V2_INIT_EXTRA to "V2InitExtra",
    )

    fun isKnown(type: Int): Boolean = type in names

    fun nameOf(type: Int): String = names[type] ?: "Unknown"
}
