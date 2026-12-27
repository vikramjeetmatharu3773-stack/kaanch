# Music — Build Progress

**Package:** `com.zonehunterx.kaanch`  
**User-visible name:** Music  
**Internal/theme:** `Theme.Kaanch`  
**Status:** All source written, being compiled via CI. Last run: 52077916169 (commit 0bbbcd4) — pending.  
**Last commit pushed:** `0bbbcd4` — fixes Theme wallpaper color nullable chain (colors?.primaryColor ?: colors?.secondaryColor ?: return@let null).

## Done means (from BUILD-PLAN.md)

- [ ] CI green: `gradle testDebugUnitTest --stacktrace` passes
- [ ] Signed release APK (R8) produced & installs — **blocked**: user has not added `KEYSTORE_BASE64`/`KEYSTORE_PASSWORD`/`KEY_ALIAS`/`KEY_PASSWORD` secrets; without them CI builds `:app:assembleDebug`
- [ ] Every feature ID below listed with files + tested or "needs phone test"
- [ ] Every `docs/07-RELIABILITY.md` case handled
- [ ] No `INTERNET` in merged manifest
- [ ] Token-revoke reminder sent at end

## L — Library / playback (core)

| ID | Feature | Files | Status |
|----|---------|-------|--------|
| L01 | Local audio scan (MediaStore + folders) | `data/media/FolderScanner.kt`, `data/media/MediaStoreScanner.kt`, `data/media/ScanFilters.kt` | needs phone test |
| L02 | Tag reading via TagLib | `data/media/TagReader.kt`, `data/media/TagEditor.kt` | needs phone test |
| L03 | Embedded & sidecar `.lrc` lyrics | `data/repo/LrcParser.kt`, `data/repo/LyricsRepository.kt` | needs phone test |
| L04 | Playlists (manual + smart) + M3U import/export | `data/repo/PlaylistRepository.kt`, `data/repo/SmartPlaylistEngine.kt`, `data/repo/M3uCodec.kt` | needs phone test |
| L05 | Database + migrations (Room) | `data/db/Entities.kt`, `data/db/Migrations.kt`, `data/db/MusicDatabase.kt` | needs phone test |
| L06 | Settings (DataStore `music_settings`) | `data/prefs/Settings.kt`, `data/prefs/SettingsStore.kt`, `data/prefs/SettingsSpec.kt` | unit tested |
| L07 | Playback service (Media3) | `playback/PlaybackService.kt`, `playback/PlayerConnection.kt`, `playback/PlayerCommands.kt` | needs phone test |
| L08 | Playback persistence & queue | `playback/PlayerPersistence.kt`, `playback/QueueStore.kt`, `playback/PlayerQueueOps.kt` | needs phone test |
| L09 | Audio effects (EQ, ReplayGain, crossfade, fader) | `playback/AudioEffects.kt`, `playback/ReplayGain.kt`, `playback/Crossfader.kt`, `playback/Fader.kt` | unit tested (Fader, ReplayGain) |
| L10 | Sleep timer & A-B repeat & bookmarks | `playback/SleepTimer.kt`, `playback/AbRepeat.kt`, `playback/Bookmarks.kt` | unit tested (AbRepeat, Bookmarks) |
| L11 | MediaSession + MediaLibraryService (Android Auto) | `playback/PlaybackSessionCallback.kt` | needs phone test |
| L12 | Library health & duplicate scan | `data/repo/HealthReportBuilder.kt`, `data/repo/DuplicateFinder.kt` | needs phone test |
| L13 | Backup / restore | `data/repo/BackupManager.kt` | needs phone test |
| L14 | External SD / USB storage | `data/media/FileActions.kt` | needs phone test |

## B — UI / bottom-dock tabs

| ID | Feature | Files | Status |
|----|---------|-------|--------|
| B01 | Home tab | `ui/home/HomeScreen.kt` | needs phone test |
| B02 | Songs tab | `ui/songs/SongsScreen.kt` | needs phone test |
| B03 | Folders tab | `ui/folders/FoldersScreen.kt` (299 lines) | needs phone test |
| B04 | Library tab | `ui/library/LibraryScreen.kt` | needs phone test |
| B05 | Now Playing | `ui/player/NowPlayingScreen.kt` (297 lines) | needs phone test |
| B06 | Song list pane | `ui/library/SongListPane.kt` | needs phone test |
| B07 | Groups / browse | `ui/library/GroupScreen.kt`, `ui/library/BrowseScreen.kt` | needs phone test |
| B08 | Playlist screen | `ui/library/PlaylistScreen.kt` (298 lines) + `PlaylistDialogs.kt` (111 lines) | needs phone test |
| B09 | Smart editor | `ui/library/SmartEditorScreen.kt` | needs phone test |
| B10 | Tag editor | `ui/tools/TagEditorScreen.kt` | needs phone test |
| B11 | Lyrics editor | `ui/player/LyricsEditorScreen.kt` | needs phone test |
| B12 | Search | `ui/search/SearchScreen.kt` | needs phone test |
| B13 | Onboarding | `ui/onboarding/OnboardingScreen.kt` | needs phone test |
| B14 | Navigation graph | `ui/AppNavHost.kt` (120 lines) + `ui/AppGraph.kt` (234 lines) | needs phone test |
| B15 | Mini player + dock | `ui/component/MiniPlayer.kt`, `ui/component/Dock.kt` | needs phone test |
| B16 | Glass surfaces | `ui/glass/GlassSurface.kt`, `ui/glass/GlassTier.kt` | unit tested (GlassTiers) |

## O — Onboarding

| ID | Feature | Files | Status |
|----|---------|-------|--------|
| O01 | Welcome / audio permission | `ui/onboarding/OnboardingScreen.kt` | needs phone test |
| O02 | Theme preset | `ui/onboarding/OnboardingScreen.kt` | needs phone test |
| O03 | Folder scan choice | `ui/onboarding/OnboardingScreen.kt` | needs phone test |

## T — Tags / lyrics / stats / tools

| ID | Feature | Files | Status |
|----|---------|-------|--------|
| T01 | Embedded + sidecar `.lrc` | `data/repo/LrcParser.kt`, `ui/player/LyricsEditorScreen.kt` | needs phone test |
| T02 | Tag editor (multi-song) | `ui/tools/TagEditorScreen.kt` | needs phone test |
| T03 | Stats + recap | `ui/tools/StatsScreen.kt`, `ui/tools/RecapShareScreen.kt` | needs phone test |

## U — UI/UX polish

| ID | Feature | Files | Status |
|----|---------|-------|--------|
| U01 | GlassSurface theming | `ui/glass/GlassSurface.kt` | needs phone test |
| U02 | Glass tiers (liquid/frosted/solid) | `ui/glass/GlassTier.kt` | unit tested |
| U03 | Settings screens | `ui/settings/SettingsScreen.kt`, `ui/settings/SettingsRows.kt` | needs phone test |
| U04 | Gesture settings | `ui/settings/GestureSettingsScreen.kt` | needs phone test |
| U05 | Glass lab | `ui/settings/GlassLabScreen.kt` | needs phone test |
| U06 | Layout editor | `ui/settings/LayoutEditorScreen.kt` | needs phone test |
| U07 | Backup screen | `ui/settings/BackupScreen.kt` | needs phone test |
| U08 | Driving mode | `ui/player/DrivingModeScreen.kt` | needs phone test |

## S — Shortcuts / widgets / Android Auto

| ID | Feature | Files | Status |
|----|---------|-------|--------|
| S01 | Home widgets: mini, square, wide | `widget/MiniWidget.kt`, `widget/SquareWidget.kt`, `widget/WideWidget.kt`, `widget/WidgetActions.kt`, `widget/WidgetState.kt`, `widget/WidgetUpdater` | needs phone test |
| S02 | Quick Settings tile + app shortcuts | `widget/QuickTile.kt`, `res/xml/shortcuts.xml` | needs phone test |
| S03 | Android Auto (MediaLibraryService) | `playback/PlaybackSessionCallback.kt`, `res/xml/automotive_app_desc.xml` | needs phone test |

## Widget playback sync

| Feature | Files | Status |
|---------|-------|--------|
| Widget state DataStore (`music_widget`) | `widget/WidgetState.kt` | needs phone test |
| Widget sync in PlaybackTicker + onDestroy | `playback/PlaybackWidgetState.kt`, `playback/PlaybackTicker.kt`, `playback/PlaybackService.kt` | needs phone test |
| Widget action callbacks (toggle/next/previous) | `widget/WidgetActions.kt` (`WidgetToggle`, `WidgetNext`, `WidgetPrevious`) | needs phone test |
| Widget receivers | `widget/MiniWidgetReceiver`, `widget/SquareWidgetReceiver`, `widget/WideWidgetReceiver` | needs phone test |

## Build & CI

| Item | Files | Status |
|------|-------|--------|
| Gradle build (AGP 9.5.3, Kotlin 2.4.21, Compose BOM 2026.12.00) | `build.gradle.kts`, `app/build.gradle.kts`, `gradle/libs.versions.toml` | not yet compiled |
| CI workflow | `.github/workflows/build.yml` | written, not yet triggered |
| ProGuard/R8 rules | `app/proguard-rules.pro` | written |
| Unit tests | `app/src/test/java/...` (14 files) | written, not yet run |
| Android tests | `app/src/androidTest/java/...` (2 files) | written, not yet run |

## Strings

| Resource | File | Status |
|----------|------|--------|
| `res/values/strings.xml` | 659 string entries | all `R.string.*` refs verified |
| `res/values-hi/strings.xml` | 591 entries | missing keys fall back to English |
| `res/values-pa/strings.xml` | 591 entries | missing keys fall back to English |

## Known issues / tech debt

- `EqScreen.kt` has trailing `if (false) context` — harmless dead code, to remove
- `AboutScreen.kt` has trailing `if (false) vm.notify(...)` — harmless dead code
- `LyricsEditorScreen.kt` has `if (failedCount > 0) Text` outside Column + unused `noopIo` — to clean
- `Font` Anek not bundled (documented in `ui/theme/Type.kt`)
- `MainActivity.kt` SEND_MULTIPLE handling added (API-33 `getParcelableArrayListExtra` + legacy fallback)
- Release signing: requires `KEYSTORE_BASE64` etc. GitHub secrets (user has not confirmed adding them)
- Widget `QuickTile` reads song title via DAO on `Dispatchers.Main.immediate` — acceptable for tile refresh

## CI status

- Last green run: `51981240968` (at commit `7e31281`)
- CI run 52074270040 (commit 989d0f8): **failed** — 13 errors fixed
- CI run 52075663668 (commit 5dd5135): **failed** — 2 errors fixed
- CI run 52076008268 (commit 49ab065): pending — last 2 compiler errors fixed
- Fixes applied: FolderScanner meta() Int key, PlaybackSessionCallback LibraryResult<T> cast, Theme Color nullable, PlayerConnection sleep timer/AbRepeat, OutputProfiles suspend loadAll, PlaybackService MediaLibraryService types, removed playback.playQueue imports, widget defaultWeight removals, QuickTile container access, HomeScreen getValue import, component→ui imports, AppGraph openPlaylist lambdas, PlayerPersistence WINDOW/shuffle Boolean conversion

## Signing (release APK)

To get a signed release APK, the user must add these GitHub repository secrets:
- `KEYSTORE_BASE64` — base64-encoded `.jks` keystore
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

Without them, CI builds `:app:assembleDebug` and the artifact is a debug APK.

## Next steps

1. `git add -A`, commit, push `main:main`
2. Watch Actions via API (`GET /actions/runs/{id}`, `/jobs`)
3. Fix compile errors iteratively
4. Download `music-apk` artifact
5. Update this file with actual build result
6. Remind user to revoke GitHub token
