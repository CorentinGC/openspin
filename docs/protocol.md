# mySPIN protocol

**This page is the only source of truth about the protocol.** Code and other documents refer to it.

Each fact has a status:

- **car**: confirmed by a journal from a real car, linked to its report;
- **prior**: published by another project, not confirmed by us;
- **unknown**: nobody has told us yet.

Cars tested so far: Alpine A110 ([A110 report](https://github.com/CorentinGC/openspin/issues/2)): handshake, frames and touch work. Sources for **prior**: [orangecar](https://github.com/sbuysse/orangecar)
(tested by its author on a Jaguar) and [MOTO-HUB](https://github.com/vincenzobpt/MOTO-HUB)
(motorcycles).

The phone is the *server* and the car is the *client*.

## Transport

| Fact | Status |
|---|---|
| USB cable, Android Open Accessory: the car is the USB host | prior |
| Strings the car announces, seen on a Jaguar: manufacturer `Jaguar`, others `Denso` and `JLR-PCV-Gen2.1-Jaguar` | prior |
| On one Jaguar this path only offered Android Auto, not mySPIN | prior |
| An A110 announces manufacturer `ALPINE`, model `ALPINE`, description `mySPIN Screen Replication`, version `1.0`, and a link to the withdrawn Bosch app for Alpine | car |
| A generic accessory filter catches it | car |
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

**On an A110 (car, [A110 report](https://github.com/CorentinGC/openspin/issues/2)):** the car announces version **1.1.3**. It sends neither 17 ClientReady nor
waits for 18 ServerReady: it asks for frames right after 14 ServerInit and 36 ServerState. It also
sends 61 VoiceSupport (`0000`) and three 67 CustomData of kind 1, whose readable text was masked.
It answers our pings with 129 Pong.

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
| 33 | Touch | car | **car**: see [Touch](#touch) |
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

## Screen and frames on an A110 (car)

- Screen 704 × 480 pixels, physical size 137 × 82 mm, pixel format 2.
- Preferred compression 2 and capabilities 7, yet it **displays JPEG frames** (compression 1) correctly.
- Every request asks for the whole screen, incremental flag 1: `x 0, y 0, w 704, h 480`.
- About 7 frames per second with full-screen JPEG at quality 80 (median 144 ms between frames). We
  do not know yet whether the phone or the car sets that limit.

## Touch

Type 33, sent by the car, 10 bytes with one finger (car, {R}):

| Field | Type | Values |
|---|---|---|
| fingers | `u8` | always 1 so far |
| action | `u8` | 1 down, 2 up, 3 move |
| x, y | `u16` each | pixels of the screen announced in ClientInit |
| unknown | `i32` | always 0, probably the finger number |

A tap is down then up at the same point. A slide is down, moves, up. The phone does not answer.
With two fingers the layout is unknown: openspin records it unparsed.

Keys (kind 5): OK 12, back 14, rotate 20 and 21, up 30, down 31, left 32, right 33.

## Unknown

- Two-finger touch, and the last `i32` of a touch.
- Whether the A110 sends keys (kind 5) from physical buttons: none seen yet.
- What compression 2 is, and whether it would be faster than JPEG.
- The meaning of CustomData kind 1 sent by the A110 at start.
- The unknown `i32` of ClientInit, and the exact meaning of its two lists.

The probe records which instruction was on screen when each message arrived, and `fake-car decode`
groups them by instruction. This is how touch was decoded.
