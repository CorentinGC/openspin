# Architecture

```
            bytes                    events, frame requests
 car  <─────────────>  protocol/  <──────────────────────>  app/
 fake-car (TCP, debug builds only)
```

| Module | What it is | Must not |
|---|---|---|
| `protocol/` | Plain Kotlin: packets, handshake, session, journal | import Android or know about USB |
| `app/` | Android: USB link, probe screen, test picture, sharing | parse protocol bytes |
| `fake-car/` | Command-line car simulator and journal decoder | be shipped in the app |

## A session

1. `MainActivity` finds the accessory and asks Android for access to it.
2. `ProbeService` (foreground, type `connectedDevice`) opens a `CarLink`: two byte streams and a name.
3. `CarSession` reads packets on its own thread and passes them to `PhoneProtocol`, a state machine
   that answers the car and emits events.
4. When the car asks for a picture, `TestPattern` draws one as a JPEG. A picture is never sent without
   a request.
5. Everything is written to a `Journal`, masked before it reaches the disk.

`Probe.state` is the only state the screen reads.

## Rules that are easy to break

- **Reads of at least 16 KB.** Android drops the rest of a USB transfer when the buffer is smaller.
- **Closing does not wake a blocked USB read.** It ends when the cable is removed, so reading has its
  own thread and unplugging is also watched through a broadcast.
- **An unknown message never ends a session.** It is recorded: that is how touch will be decoded.
- **The release build has no Internet permission and no TCP link.** `FakeCarLink` has one version in
  `src/debug` and an empty one in `src/release`.

Decisions and their reasons are in [decisions/](decisions/).
