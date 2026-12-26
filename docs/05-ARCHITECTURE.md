# Architecture

Kotlin, Jetpack Compose, Media3, Room 2.8, DataStore. Manual dependency injection through one `AppContainer` (fewer build plugins, fewer errors). One Gradle module until the app is large.

## Packages (under com.zonehunterx.kaanch)
```
core/        AppContainer, dispatchers, CrashLog, Result types
data/media/  MediaStore scanner, SAF folder scanner, tag reader
data/db/     entities, DAOs, migrations
data/prefs/  settings
data/repo/   LibraryRepository, PlaylistRepository, StatsRepository
playback/    PlaybackService, PlayerConnection, QueueStore, SleepTimer, AudioEffects
ui/theme/    colours, type, shapes
ui/glass/    GlassSurface and tiers
ui/component/ rows, cards, seek bar, mini player
ui/home|songs|folders|library|player|settings|onboarding/
widget/      home screen widgets
```

## Flow
Screen -> ViewModel (StateFlow) -> Repository -> Room / MediaStore
Screen -> ViewModel -> MediaController -> PlaybackService -> ExoPlayer

## Playback rules
- One `MediaSessionService` owns ExoPlayer and the session. Media3 runs the foreground service and notification.
- Android 17 restricts background audio. Playback must start from a user action (app, notification, headset) with the media service running. Never auto-start audio from boot.
- After a long pause or end of queue, let the service stop. Resume only when the user asks.
- The controller sends media IDs; the service turns them into content URIs (`onAddMediaItems`).
- Send a window of about 500 items, not the whole library, so large libraries do not overflow inter-process limits. Keep the full queue in QueueStore and top up the window.
- Test on Android 17: `adb shell cmd audio set-enable-hardening throw` (needs a computer).

## Scanning
- All mode: query MediaStore off the main thread, then compare with the database: add, update, remove. Watch changes with a ContentObserver, debounced 2 s.
- Folder mode: `ACTION_OPEN_DOCUMENT_TREE`, persist the URI permission, walk the tree in the background, read tags with MediaMetadataRetriever, cache by (uri, size, modified). Show progress and allow cancel.
- One broken file is logged and skipped. It never stops the scan.

## Writing files
Tag edit: `MediaStore.createWriteRequest` (Android 11+), copy to cache, edit the copy, verify it opens, then write back. Delete: `createDeleteRequest`. On Android 10 handle `RecoverableSecurityException`.
Libraries: see BUILD-PLAN.md.
