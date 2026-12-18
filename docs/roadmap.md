# Roadmap

| Step | State |
|---|---|
| 1. Protocol, simulator, probe app | done |
| 2. A real car answers | done on an A110; other cars [welcome](car-test.md) |
| 3. Decode touch | done, one finger |
| 4. Show phone apps (navigation, music) on the car screen | **current: studying an Android Auto relay** |
| 5. Relay box, to drop the cable | idea, not started |

## Step 4

The idea: openspin acts as an Android Auto head unit on the phone, and sends its picture to the car
over mySPIN, so navigation and music apps work as they do in a car with Android Auto. Before any
code, we check licences and whether this needs material from Google that cannot be published. The
result will be written in [decisions/](decisions/). If it cannot be done cleanly, the fallback is an
openspin home screen with music controls.

## Out of scope

iPhone, the Play Store, anything that modifies the car.
