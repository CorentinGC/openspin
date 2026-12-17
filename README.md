<div align="center">

# openspin

**Open-source Android app for cars whose screen speaks Bosch mySPIN, starting with the Alpine A110.**

[![CI](https://github.com/CorentinGC/openspin/actions/workflows/ci.yml/badge.svg)](https://github.com/CorentinGC/openspin/actions/workflows/ci.yml)
[![Licence: GPL-3.0](https://img.shields.io/badge/licence-GPL--3.0-blue)](LICENSE)
![Android 9+](https://img.shields.io/badge/Android-9%2B-3DDC84)

English · [Français](README.fr.md)

<img src="docs/images/car-screen.jpg" width="560" alt="Test picture sent to the car: colour bars and five numbered targets">

</div>

> [!WARNING]
> **Experimental. It has never been tested in a real car.** It works against the simulator in this
> repository, which is built from what other projects published. Use it parked, never while driving.

## Why

The first Alpine A110 generation shows phone apps through mySPIN, over a USB cable. The companion app
left the stores, so the car still has its mySPIN menu but nothing to connect to. openspin aims to
bring that screen back to life.

## What it does today

This first version is a **probe**. It answers one question: will the car talk to us?

1. It finds the car over USB and shows the name the car announces.
2. It runs the mySPIN handshake and shows the version and the screen size.
3. It sends the test picture above and guides you through a few touches.
4. It saves a journal that you can share. The app has no Internet permission, so nothing leaves the
   phone unless you send it.

Maps, music and the rest come after a car has answered: see the [roadmap](docs/roadmap.md).

## Cars

| Car | Connects | Picture | Touch |
|---|---|---|---|
| Simulator (`fake-car`) | yes | yes | not simulated |
| Alpine A110 with a mySPIN menu | **to test** | to test | to test |
| Other mySPIN cars and motorcycles | to test | to test | to test |

Own one? Ten minutes and a USB cable are enough: follow the [car test guide](docs/car-test.md).

## Install

Download the APK from the [releases](https://github.com/CorentinGC/openspin/releases) and open it on
an Android 9 or later phone. Android asks you to allow installs from your browser.

## Build

You need JDK 21 and the Android SDK (platform 37). Set `ANDROID_HOME`, then:

```sh
./gradlew build
```

No car is needed to develop: see [development](docs/development.md).

## Questions

**Does it work over Bluetooth or Wi-Fi?** Not as far as we know: these cars expect mySPIN on the USB
cable. A small box in the car could relay it one day, see the roadmap.

**iPhone?** No. Apple restricts USB accessory access to approved manufacturers.

**Android Auto?** It is a different protocol. openspin does not add it to the car.

## Documentation

[Architecture](docs/architecture.md) · [Protocol](docs/protocol.md) · [Privacy](docs/privacy.md) ·
[Legal](docs/legal.md) · [Contributing](CONTRIBUTING.md) · [Changelog](CHANGELOG.md)

## Credits and licence

The protocol knowledge comes from [orangecar](https://github.com/sbuysse/orangecar) and
[MOTO-HUB](https://github.com/vincenzobpt/MOTO-HUB); details in [NOTICE](NOTICE).
Released under [GPL-3.0](LICENSE). Not affiliated with Alpine, Renault or Bosch.
