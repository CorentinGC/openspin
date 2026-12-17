# 1. Foundations

Date: 2026-12-17. Status: accepted.

| Decision | Reason | Rejected |
|---|---|---|
| Ship a probe before an app | No one has shown that an A110 answers; a probe costs little and settles it | Building the full app first |
| USB cable | The only link these cars are known to use for mySPIN | Bluetooth, Wi-Fi |
| `protocol/` without Android | Tests in seconds, and a simulator can share the code | One Android module |
| TCP link in debug builds only | Development without a car, while the release keeps no Internet permission | A hidden switch in the release |
| JPEG frames | Part of the published protocol, supported by Android, small | Raw pixels |
| Generic USB filter | The names an A110 announces are unknown | Guessing a name and missing the car |
| GPL-3.0 | Compatible with orangecar, and improvements stay open | MIT, AGPL |
| Release signed on the maintainer's machine | The key never reaches GitHub | Signing in CI |
