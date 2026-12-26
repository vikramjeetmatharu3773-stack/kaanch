# Data

Stable song key = relativePath + fileName + size. MediaStore IDs can change after a rescan or restore, so never store only the ID.

| Table | Columns |
|---|---|
| song | key (PK), mediaId, uri, title, artist, albumArtist, album, albumId, genre, composer, year, track, disc, durationMs, sizeBytes, mime, bitrate, sampleRate, folder, dateAdded, dateModified, replayTrackDb, replayAlbumDb, present |
| song_user | songKey (PK), favorite, rating, lyricsOffsetMs, resumeMs |
| tag | id, name |
| song_tag | songKey, tagId |
| playlist | id, name, coverUri, smartRulesJson, createdAt, updatedAt |
| playlist_item | id, playlistId, songKey, position |
| queue_item | position (PK), songKey, originalPosition |
| play_event | id, songKey, startedAt, playedMs, completed |
| bookmark | id, songKey, positionMs, label |
| folder_rule | id, uri, include |

Indexes: song(artist), song(album), song(folder), play_event(songKey), playlist_item(playlistId, position).

Rules
- A file that disappears is marked present = false, not deleted, so favourites and playlists survive a removed SD card.
- Every schema change has a written Migration and a migration test. Never use destructive migration.
- Export the Room schema to the repo.

## Backup file (.musicbackup, JSON)
{ "version": 1, "settings": {}, "glassPresets": [], "playlists": [], "userData": [], "tags": [], "stats": [] }
Songs are referenced by stable key. Import validates the whole file first, then applies in one transaction.
