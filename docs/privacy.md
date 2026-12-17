# Privacy

The app has no Internet permission, no account and no analytics. Journals stay in its private storage
(the last 10) until you share one, and uninstalling the app deletes them.

## What a journal contains

| Recorded | Never recorded |
|---|---|
| App version, Android version, phone model | USB serial number of the car |
| USB name, model and version announced by the car | Vehicle data messages (speed, position…): only their size |
| mySPIN version, screen size and formats | The pictures sent |
| Type, size, time and bytes of the other messages | Readable text of 6 characters or more inside those bytes |
| The instruction on screen at each moment | Any file, contact or account of your phone |

## The limit

Masking only recognises readable text. Messages we do not understand are kept as raw bytes, because
they are what we need to decode, and nobody can promise that such bytes say nothing about your car.

Before you publish a journal, open it in a text editor: it is plain text, one line per message. Look
at the `link` line and at the messages named `Unknown`. If you have a doubt, say so in the report and
**do not attach the file**.

Pictures you attach are your responsibility: hide the plate, faces and addresses.

## In this repository

`scripts/check-anonymity.sh` runs before each commit and in CI. It refuses e-mail addresses, private
network addresses, vehicle identification numbers, GPS coordinates, serial numbers and home folders.
Raw journals are not committed: tests use hand-made data.
