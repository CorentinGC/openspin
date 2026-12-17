# Test in your car

English · [Français](car-test.fr.md)

Ten minutes. **Parked, handbrake on.** Nothing is installed or changed in the car.

## You need

- an Android 9 or later phone, with the APK from the [releases](https://github.com/CorentinGC/openspin/releases);
- a USB **data** cable: if your computer sees the phone through it, it is one;
- a car with a mySPIN entry in its menu.

## Steps

1. Switch the car on and wait for its screen to start.
2. Plug the phone into the USB port that carries data, not a charge-only one.
3. Open **mySPIN** on the car screen.
4. If Android offers to open openspin, accept. Otherwise open openspin and press **Start**. Accept the
   USB access request.
5. If a picture appears in the car, follow its instructions. Each one lasts 7 seconds and there are 7.
   Do exactly what is asked and nothing else: that is what makes touch readable.
6. Take a photo of the car screen. Check that no plate, face or address is visible.
7. Press **Stop**, then **Share the journal** and save the file.
8. Open a [vehicle report](https://github.com/CorentinGC/openspin/issues/new?template=vehicle-report.yml)
   and attach the journal. Read [what it contains](privacy.md) first.

## What you may see

| On the phone | Meaning | What to do |
|---|---|---|
| No car detected | The car did not open its USB link | Try another cable, the other port, and opening mySPIN before plugging in |
| Car detected, talking to it, and nothing more | The car waits for something we do not know | Wait one minute, stop, share the journal |
| The car is displaying our picture | **It works** | Follow the car screen, share the journal and a photo |
| Session ended with an error | The car hung up | Share the journal |

Every result is useful, failures included. "No car detected" produces no journal: report it with the
car, its year and what you tried.

If it stays stuck, unplug the cable: the car goes back to normal.
