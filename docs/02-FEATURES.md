# Feature catalogue
P1 to P8 = roadmap phase. Nothing is "done" until its phase checks pass.

## Library
| ID | Feature | Phase |
|---|---|---|
| L01 | Auto scan with MediaStore, refresh on file changes | P1 |
| L02 | Scan one chosen folder (Storage Access Framework), including .nomedia folders | P2 |
| L03 | Include and exclude folder lists | P2 |
| L04 | Skip files shorter than N seconds or smaller than N KB | P2 |
| L05 | Songs, albums, artists, album artists, genres, composers, years, folders | P1-P2 |
| L06 | Sort by name, artist, album, date added, date changed, duration, size, plays; up or down | P2 |
| L07 | List, compact, grid (2 to 5 columns) per tab | P2 |
| L08 | Fast scrollbar with letter bubble | P2 |
| L09 | Instant search across title, artist, album, file name, lyrics | P2 |
| L10 | Multi-select: play, queue, add to playlist, share, delete | P2 |
| L11 | Multi-artist splitting with chosen separators and exceptions | P6 |
| L12 | Duplicate finder | P7 |
| L13 | Missing metadata and broken file report | P7 |
| L14 | External SD card and USB storage, safe removal | P2 |

## Playback
| ID | Feature | Phase |
|---|---|---|
| B01 | Background play, notification, lock screen, headset buttons | P0 |
| B02 | Audio focus, pause on unplug, resume after call (option) | P0-P3 |
| B03 | Queue: reorder, remove, save as playlist, play next, add to end | P3 |
| B04 | Shuffle (true shuffle, album shuffle), repeat off/all/one | P3 |
| B05 | Restore queue and position after restart | P3 |
| B06 | Gapless | P3 |
| B07 | Speed 0.25x to 3x and pitch, separately | P3 |
| B08 | Skip silence, mono, left/right balance | P5 |
| B09 | Sleep timer: minutes, end of song, end of queue, fade out | P3 |
| B10 | A-B repeat, bookmarks, resume position for long files | P6 |
| B11 | Fade on play, pause and seek | P5 |
| B12 | ReplayGain track and album, preamp, clipping guard | P5 |
| B13 | Equalizer with presets, bass boost, virtualizer, loudness (hidden if unsupported) | P5 |
| B14 | Per-output profiles (speaker, wired, Bluetooth) | P6 |
| B15 | Crossfade (needs a second player; build last, keep off by default) | P8 |
| B16 | USB DAC bit-perfect output on Android 14+ where the device supports it | P8 |

Formats: whatever the phone and Media3 decode (MP3, AAC/M4A, FLAC, WAV, OGG, Opus and more). Show "not supported on this phone" and skip otherwise. ALAC, APE, WMA and DSD need extra decoders and are not promised.

## Organise
| ID | Feature | Phase |
|---|---|---|
| O01 | Playlists: create, rename, cover, reorder, duplicate | P3 |
| O02 | Favourites, 0-5 star rating, own mood tags | P3 |
| O03 | Smart playlists with rules (genre, year, plays, rating, added date, folder) | P6 |
| O04 | M3U / M3U8 import and export | P6 |
| O05 | Recently added, recently played, most played, never played | P3 |
| O06 | Edit tags and cover, single and batch, with system write permission | P7 |
| O07 | Delete with system confirmation; share; set as ringtone | P7 |

## Lyrics
| ID | Feature | Phase |
|---|---|---|
| T01 | Embedded and sidecar .lrc lyrics, synced or plain | P6 |
| T02 | Tap a line to seek, offset adjust, size and alignment | P6 |
| T03 | Editor with tap-to-sync | P6 |

## Look and control
| ID | Feature | Phase |
|---|---|---|
| U01 | Liquid glass with three quality tiers | P4 |
| U02 | Themes: light, dark, AMOLED, from artwork, from wallpaper, custom colours | P4 |
| U03 | Glass Lab with presets and export | P4 |
| U04 | Layout editor for home, tabs, player buttons, list rows | P6 |
| U05 | Player styles: artwork, vinyl, lyrics focus, minimal | P6 |
| U06 | Visualiser (opt-in; needs record-audio permission, so ask only when turned on) | P8 |
| U07 | Gestures: swipe, double tap, long press, all remappable | P6 |
| U08 | Driving mode with very large controls | P7 |

## System
| ID | Feature | Phase |
|---|---|---|
| S01 | Home widgets: mini, square, wide | P7 |
| S02 | Quick Settings tile and app shortcuts | P7 |
| S03 | Android Auto (MediaLibraryService) | P8 |
| S04 | Open audio files from other apps | P3 |
| S05 | Backup and restore everything to one file | P6 |
| S06 | Local stats and yearly recap with share image | P7 |
| S07 | Accessibility: TalkBack, large text, reduce motion, reduce transparency | every phase |
| S08 | Settings search and per-section reset | P4 |
| S09 | Local crash log viewer with share button | P1 |
