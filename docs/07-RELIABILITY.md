# Reliability

## Failure cases every build must survive
| Case | Required behaviour |
|---|---|
| Permission denied or removed later | Explain and offer to allow or pick a folder |
| Empty library | Friendly empty screen |
| 20,000 songs | Smooth scroll: lazy lists with stable keys, thumbnails sized to the view |
| Corrupt or unsupported file | Skip; stop after 5 failures in a row |
| File deleted or SD card pulled while playing | Skip, mark missing, no crash |
| No artwork, very long or empty tags, any script | Placeholder, ellipsis |
| Phone call, another player, Bluetooth disconnect | Pause or duck correctly |
| App killed by the system | Queue and position return |
| Rotation, split screen, font scale 1.4, dark/light switch | State kept, nothing clipped |
| Battery saver or old phone | Solid glass tier |
| Storage full during backup or tag edit | Original file stays intact |
| Equalizer not available | Control hidden, no crash |

## Guard rails
- Wrap platform calls (effects, metadata, file access) in runCatching and log the failure.
- Uncaught exception handler writes `files/crash.txt`, then passes to the system handler. Settings shows and shares it. Nothing is uploaded.
- StrictMode on in debug builds.

## Tests
- Unit: queue and shuffle logic, LRC parser, M3U parser, smart playlist rules, settings defaults.
- Database: DAO and migration tests.
- UI: onboarding, play a song, search, playlist create.
- Manual before each release: every row of the table above, on Android 10-11, 12 and 13+ (emulators are fine).

## Speed targets (check on your phone)
Cold start under 1.5 s with a cached library. Sound within 300 ms of a tap. No visible stutter when scrolling or opening the player.
