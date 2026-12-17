# Contributing

Thank you for helping. Issues may be written in English or French; code and documentation are in
English.

## Without coding

- **Test in your car.** This is what the project needs most: [guide](docs/car-test.md), then a
  [vehicle report](https://github.com/CorentinGC/openspin/issues/new?template=vehicle-report.yml).
- Tell us what you remember of the original app: screens, car models, years. Descriptions only,
  [no file](docs/legal.md).

## With code

1. For anything larger than a fix, open an issue first.
2. Set up the project: [development](docs/development.md).
3. Keep one subject per pull request, with a test when behaviour changes.
4. Run `./gradlew build` and `scripts/check-anonymity.sh`.
5. Use [Conventional Commits](https://www.conventionalcommits.org): `fix: accept version 1.3`.

## Rules

- A protocol fact goes in [docs/protocol.md](docs/protocol.md) first, with its source and its status.
- Nothing proprietary: no APK, SDK, decompiled code or key.
- No personal data: no raw journal, plate, VIN, position or e-mail address.
- `app/` release builds never get Internet access.
- Files start with `// SPDX-License-Identifier: GPL-3.0-only`. Your contribution is under GPL-3.0.

AI assistants are welcome if you understand and have tested what you submit. Their instructions are in
[AGENTS.md](AGENTS.md).
