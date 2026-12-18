# Development

## Set up

- JDK 21. The one in Android Studio works: point `JAVA_HOME` to it.
- Android SDK, platform 37, with `ANDROID_HOME` set or `sdk.dir` in `local.properties`.
- Once per clone: `git config core.hooksPath .githooks`

To block your own private words (name, plate…), list them in `.scrub-local`, one per line. Git
ignores that file.

## Commands

| Goal | Command |
|---|---|
| Everything CI runs | `./gradlew build` |
| Protocol and simulator tests, a few seconds | `./gradlew :protocol:test :fake-car:test` |
| Install the debug app | `./gradlew :app:installDebug` |
| Check the anonymity guard | `scripts/test-guard.sh` |

## Try it without a car

```sh
./gradlew :app:installDebug :fake-car:installDist
adb reverse tcp:7070 tcp:7070
fake-car/build/install/fake-car/bin/fake-car serve --scenario NORMAL --out build/frames
```

Press **Use fake car (debug)** in the app. The pictures the car receives land in `build/frames`.
Options: `--port`, `--size 800x480`, `--frames 100`, and `--scenario`:

| Scenario | The car… |
|---|---|
| `NORMAL` | behaves as documented |
| `UNKNOWN_VERSION` | announces a version nobody has seen |
| `TRUNCATED` | stops in the middle of a packet |
| `SILENT` | connects and says nothing |
| `UNPLUG` | disappears after a few pictures |
| `UNKNOWN_MESSAGES` | also sends undocumented messages |
| `TOUCH` | taps between frames, as an A110 does |

The simulator proves that both sides agree with [protocol.md](protocol.md). It does not prove that a
real car does.

## Read a journal

```sh
fake-car/build/install/fake-car/bin/fake-car decode captures/journal.jsonl
```

This prints the milestones, the message counts, and the unknown messages grouped by the instruction
that was on screen. Keep journals in `captures/`, which Git ignores.

## Release

1. Update `VERSION` (it sets the Android version too) and [CHANGELOG.md](../CHANGELOG.md).
2. Build with the release key, which is never in the repository or on GitHub. Gradle reads
   `~/.config/openspin/signing.properties` (`storeFile`, `password`, `keyAlias`). Without it the APK is
   left unsigned.
3. Check that `aapt2 dump permissions` lists no Internet permission.
4. Tag `vX.Y.Z` and attach the APK and its SHA-256 to the GitHub release.
