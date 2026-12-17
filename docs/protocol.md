# mySPIN protocol

**This page is the only source of truth about the protocol.** Code and other documents refer to it.

Each fact has a status:

- **car**: confirmed by a journal from a real car, linked to its report;
- **prior**: published by another project, not confirmed by us;
- **unknown**: nobody has told us yet.

Nothing is marked **car** so far. Sources for **prior**: [orangecar](https://github.com/sbuysse/orangecar)
(tested by its author on a Jaguar) and [MOTO-HUB](https://github.com/vincenzobpt/MOTO-HUB)
(motorcycles).

The phone is the *server* and the car is the *client*.

## Transport

| Fact | Status |
|---|---|
| USB cable, Android Open Accessory: the car is the USB host | prior |
| Strings the car announces, seen on a Jaguar: manufacturer `Jaguar`, others `Denso` and `JLR-PCV-Gen2.1-Jaguar` | prior |
| On one Jaguar this path only offered Android Auto, not mySPIN | prior |
| Strings announced by an A110 | **unknown** |
| No authentication or encryption seen | prior |

## Encoding (prior)

Everything is little endian.

| Item | Layout |
|---|---|
| Packet | type `u8`, metadata `i32`, length `i32`, then the payload |
| String | encoding `u8` (1 UTF-8, 2 ISO-8859-1), length `u16`, then the bytes |

## Handshake (prior)

```
car   →  1 ClientVersion
phone →  2 VersionAck
car   → 11 ClientInit
phone → 12 ClientInitAck, 14 ServerInit, 18 ServerReady (version 1.2 and later)
car   → 17 ClientReady
phone → 68 PhoneTime, 36 ServerState
car   → 25 FrameRequest     ┐
phone → 26 Frame            ┘ repeated
```

The original phone app sends 128 Ping every 500 ms from the moment the link opens.

## Messages (prior)

| Type | Name | From | Payload |
|---|---|---|---|
| 1 | ClientVersion | car | major, minor, build `u16` |
| 2 | VersionAck | phone | 1 `u8` |
| 11 | ClientInit | car | name; width, height, physical width, physical height `u16`; unknown `i32`; pixel format `u8`; endianness `u8`; preferred compression `i32`; level `u8`; compression capabilities `i32`; then two counted lists, of `u16` and of `u8` |
| 12 | ClientInitAck | phone | 1 `u8` |
| 14 | ServerInit | phone | name, then fields that depend on the version, see below |
| 17 | ClientReady | car | 1 `u8` |
| 18 | ServerReady | phone | 1 `u8` |
| 21 / 22 | SetPixelFormat / ack | car / phone | |
| 23 / 24 | SetCompression / ack | car / phone | |
| 25 | FrameRequest | car | version 2 only: screen `i32`; x, y, width, height `u16`; incremental `u8` |
| 26 | Frame | phone | version 2 only: screen `i32`; 1 `u8`; x, y, width, height `u16`; pixel format, endianness `u8`; compression `i32` (1 is JPEG); level `u8`; 100, 100; size `i32`; the picture |
| 35 | ClientState | car | |
| 36 | ServerState | phone | pairs (2, 0) and (4, 1); version 2 adds `i32` 0 |
| 54 / 55 | SubscribeVehicleData / VehicleData | phone / car | never recorded, see [privacy](privacy.md) |
| 61 | VoiceSupport | | |
| 67 | CustomData | car | kind `u8`, action `u16`, length `u16`, data. Kind 5 is a key |
| 68 | PhoneTime | phone | 2 `u8`, 4 `u16`, 8 `u16`, milliseconds `i64` |
| 69 | Language | | |
| 128 / 129 | Ping / Pong | both | 0 |
| 169 | V2InitExtra | | version 2 only |

ServerInit sends the name `mySPIN Android Server`, then 1, 1, 1 and the capabilities `i32`; version
1.1 adds `Android`; version 1.2 adds an empty string. Payload sizes are 31, 41 and 44 bytes.

Keys (kind 5): OK 12, back 14, rotate 20 and 21, up 30, down 31, left 32, right 33.

## Unknown

- The **touch** message: its type and its layout.
- What an **A110** announces: version, resolution, pixel format.
- Whether an A110 refuses an app that is not on a list of approved apps.
- The unknown `i32` of ClientInit, and the exact meaning of its two lists.

The probe records which target was on screen when each unknown message arrived. Comparing the targets
gives the layout: `fake-car decode` does the grouping.
