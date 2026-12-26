# Feature catalogue
All of these are required in the finished app.

## Library
| ID | Feature |
|---|---|
| L01 | Auto scan with MediaStore, refresh on file changes |
| L02 | Scan one chosen folder (Storage Access Framework), including .nomedia folders |
| L03 | Include and exclude folder lists |
| L04 | Skip files shorter than N seconds or smaller than N KB |
| L05 | Songs, albums, artists, album artists, genres, composers, years, folders |
| L06 | Sort by name, artist, album, date added, date changed, duration, size, plays; up or down |
| L07 | List, compact, grid (2 to 5 columns) per tab |
| L08 | Fast scrollbar with letter bubble |
| L09 | Instant search across title, artist, album, file name, lyrics |
| L10 | Multi-select: play, queue, add to playlist, share, delete |
| L11 | Multi-artist splitting with chosen separators and exceptions |
| L12 | Duplicate finder |
| L13 | Missing metadata and broken file report |
| L14 | External SD card and USB storage, safe removal |

## Playback
| ID | Feature |
|---|---|
| B01 | Background play, notification, lock screen, headset buttons |
| B02 | Audio focus, pause on unplug, resume after call (option) |
| B03 | Queue: reorder, remove, save as playlist, play next, add to end |
| B04 | Shuffle (true shuffle, album shuffle), repeat off/all/one |
| B05 | Restore queue and position after restart |
| B06 | Gapless |
| B07 | Speed 0.25x to 3x and pitch, separately |
| B08 | Skip silence, mono, left/right balance |
| B09 | Sleep timer: minutes, end of song, end of queue, fade out |
| B10 | A-B repeat, bookmarks, resume position for long files |
| B11 | Fade on play, pause and seek |
| B12 | ReplayGain track and album, preamp, clipping guard |
| B13 | Equalizer with presets, bass boost, virtualizer, loudness (hidden if unsupported) |
| B14 | Per-output profiles (speaker, wired, Bluetooth) |
| B15 | Crossfade (needs a second player; keep off by default) |
| B16 | USB DAC bit-perfect output on Android 14+ where the device supports it |

Formats: whatever the phone and Media3 decode (MP3, AAC/M4A, FLAC, WAV, OGG, Opus and more). Show "not supported on this phone" and skip otherwise. ALAC, APE, WMA and DSD need extra decoders and are not promised.

## Organise
| ID | Feature |
|---|---|
| O01 | Playlists: create, rename, cover, reorder, duplicate |
| O02 | Favourites, 0-5 star rating, own mood tags |
| O03 | Smart playlists with rules (genre, year, plays, rating, added date, folder) |
| O04 | M3U / M3U8 import and export |
| O05 | Recently added, recently played, most played, never played |
| O06 | Edit tags and cover, single and batch, with system write permission |
| O07 | Delete with system confirmation; share; set as ringtone |

## Lyrics
| ID | Feature |
|---|---|
| T01 | Embedded and sidecar .lrc lyrics, synced or plain |
| T02 | Tap a line to seek, offset adjust, size and alignment |
| T03 | Editor with tap-to-sync |

## Look and control
| ID | Feature |
|---|---|
| U01 | Liquid glass with three quality tiers |
| U02 | Themes: light, dark, AMOLED, from artwork, from wallpaper, custom colours |
| U03 | Glass Lab with presets and export |
| U04 | Layout editor for home, tabs, player buttons, list rows |
| U05 | Player styles: artwork, vinyl, lyrics focus, minimal |
| U06 | Visualiser (opt-in; needs record-audio permission, so ask only when turned on) |
| U07 | Gestures: swipe, double tap, long press, all remappable |
| U08 | Driving mode with very large controls |

## System
| ID | Feature |
|---|---|
| S01 | Home widgets: mini, square, wide |
| S02 | Quick Settings tile and app shortcuts |
| S03 | Android Auto (MediaLibraryService) |
| S04 | Open audio files from other apps |
| S05 | Backup and restore everything to one file |
| S06 | Local stats and yearly recap with share image |
| S07 | Accessibility: TalkBack, large text, reduce motion, reduce transparency |
| S08 | Settings search and per-section reset |
| S09 | Local crash log viewer with share button |
