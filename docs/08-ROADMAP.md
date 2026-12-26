# Roadmap
One card = one commit. Do not open the next phase until every check in this one passes.

## P0 Prove the base
- P0-1 Build the starter on Actions. Check: APK installs.
- P0-2 Play test. Check: songs list, play, screen off, notification pause/next, unplug pauses.
- P0-3 Fixed signing key: create a keystore once, store it base64 in GitHub Secrets, sign every build with it. Never commit it. Keep a copy safe. Check: new APK installs over the old one.

## P1 Skeleton
- P1-1 AppContainer and CrashLog. Check: forced test crash appears in the log.
- P1-2 Navigation with 4 tabs and dock. Check: back button behaves.
- P1-3 Artwork with Coil, placeholder. Check: no jank in a long list.
- P1-4 Full player screen with seek bar. Check: time matches notification.
- P1-5 Albums and artists tabs. Check: counts are right.

## P2 Library
- P2-1 Room and repository. Check: second launch is instant.
- P2-2 Change detection. Check: a copied song appears without restart.
- P2-3 Folder picker, include/exclude, filters. Check: a .nomedia folder works when chosen.
- P2-4 Search, sort, grid, fast scroll, multi-select.

## P3 Playback and playlists
- P3-1 Queue screen. P3-2 Shuffle and repeat. P3-3 Restore after kill.
- P3-4 Playlists, favourites, ratings. P3-5 Sleep timer, speed, pitch. P3-6 Open-with from file managers.
Check: kill the app from recents and reopen; queue is intact.

## P4 Design
- P4-1 Theme and settings screen. P4-2 Solid glass. P4-3 Frosted. P4-4 Liquid with backdrop 2.0.2.
- P4-5 Colours from artwork. P4-6 Glass Lab. P4-7 Onboarding.
Check: all three tiers, text stays readable on a white album cover.

## P5 Sound
- P5-1 EQ and effects. P5-2 ReplayGain. P5-3 Mono, balance, skip silence, fades.
Check: effects survive song changes; unsupported controls are hidden.

## P6 Power features
Lyrics, smart playlists, M3U, layout editor, gestures, player styles, artist splitting, bookmarks, per-output profiles, backup and restore.
Check: export, clear data, import: everything returns.

## P7 System and tools
Widgets, tile, shortcuts, tag editor, delete and ringtone, duplicates, reports, stats and recap, driving mode.
Check: a failed tag write leaves the original file playable.

## P8 Hard extras (ship without them if needed)
Crossfade, visualiser, Android Auto, USB bit-perfect.

## Release
R8 release build tested, Hindi and Punjabi reviewed by a person, licences screen, privacy text ("no data leaves your phone"), screenshots, version number raised.
