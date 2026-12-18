# openspin, for coding agents

Open-source Android app speaking Bosch mySPIN to car screens over USB. Public repository, GPL-3.0.
Tested in one car only, an Alpine A110 (probe: picture and touch). Claim nothing beyond
`docs/protocol.md`.

## Read only what the task needs

| Task | Read |
|---|---|
| Anything | this file |
| Protocol, simulator | `docs/protocol.md` |
| Android app | `docs/architecture.md` |
| Journal from a car | output of `fake-car decode`, **never the raw file** |
| Commands, release | `docs/development.md` |
| What to do next | `docs/roadmap.md`, open GitHub issues |

## Hard rules

1. No personal data anywhere, commit messages included: names, e-mails, VIN, plates, positions, serial
   numbers, home folders. Never bypass the pre-commit guard.
2. No proprietary material: APK, SDK, decompiled code, keys. No code copied from MOTO-HUB (AGPL).
3. `docs/protocol.md` is the only source of truth. Do not invent a protocol fact: mark it `unknown`.
   A fact becomes `car` only with a journal from a real car.
4. `protocol/` has no Android import. `app/` does not parse protocol bytes.
5. The release build has no Internet permission and no TCP link.
6. An unknown message is recorded and never ends a session. Journal data is masked before writing.

## Conventions

- Kotlin, warnings are errors, files under 400 lines, early returns, `is/has/can` for booleans.
- Test first in `protocol/`. Versions live in `gradle/libs.versions.toml`.
- Interface texts in `values/` and `values-fr/`, both in the same commit.
- Conventional Commits in English. Do not push or publish without the maintainer's agreement.

## Check

```sh
./gradlew -q :protocol:test :fake-car:test   # seconds, use it while working
./gradlew -q build                           # before finishing
```

Use `-q` and filter long outputs. Report what you did not verify.
