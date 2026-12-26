# Music: complete app build plan

## Prompt (give this file and the whole folder to a coding agent)
Build the complete Android app "Music" from this folder. Do not split delivery into versions, demos or phases, and do not stop to ask for approval. Write every file in the manifest, implement every feature in docs/02-FEATURES.md, then build the APK. Compile as often as you need and fix errors yourself. Finish only when every item under "Done means" is true. If something cannot be done, say which feature and why. Never fake it, leave a stub or a TODO, or claim an untested thing works. Save progress in docs/PROGRESS.md so a new session can continue from it.

## Fixed decisions
- Name shown to users: Music. Package: com.zonehunterx.kaanch (internal, keep).
- Kotlin, Compose, Media3, Room, DataStore, manual DI, one module. minSdk 29, targetSdk 37.
- Offline only. No INTERNET permission.
- Design: docs/03. Settings: docs/04. Structure: docs/05. Data: docs/06. Safety cases: docs/07. Coding rules: AGENTS.md.

## Extra libraries
Versions already set are in gradle/libs.versions.toml (Room: 2.8.5, KSP: 2.3.16, backdrop: 2.0.2). For the rest, look up the latest compatible stable release on Google Maven or Maven Central. Never guess.
- androidx.room:room-runtime, room-ktx, room-compiler (KSP)
- io.github.kyant0:backdrop
- androidx.navigation:navigation-compose
- io.coil-kt.coil3:coil-compose
- androidx.datastore:datastore-preferences
- androidx.palette:palette-ktx
- sh.calvin.reorderable:reorderable
- org.jetbrains.kotlinx:kotlinx-serialization-json (with the Kotlin serialization plugin)
- androidx.glance:glance-appwidget
- io.github.kyant0:taglib (tag editing)
- junit:junit and androidx.room:room-testing (tests)

## File manifest
Paths are under app/src/main/java/com/zonehunterx/kaanch/. Each name is a .kt file. Split any file over 300 lines.

| Folder | Files | Features |
|---|---|---|
| (root) | MusicApp, MainActivity | start-up, open-with (S04) |
| core/ | AppContainer, Dispatchers, CrashLog, Permissions | S09 |
| data/media/ | MediaStoreScanner, FolderScanner, ScanFilters, ChangeObserver, ArtistSplitter, FileActions, TagEditor | L01-L04, L11, L14, O06, O07 |
| data/db/ | MusicDatabase, Entities, SongDao, PlaylistDao, StatsDao, Migrations | docs/06 |
| data/prefs/ | Settings, SettingsStore, GlassPresetStore | docs/04 |
| data/repo/ | LibraryRepository, SearchRepository, PlaylistRepository, SmartPlaylistEngine, StatsRepository, LyricsRepository, LrcParser, M3uCodec, BackupManager, DuplicateFinder, HealthReport | L05-L09, L12, L13, O01-O05, T01, S05, S06 |
| playback/ | PlaybackService (MediaLibraryService), LibraryTree, PlayerConnection, QueueStore, ShuffleOrder, SleepTimer, AbRepeat, Bookmarks, Fader, Crossfader, AudioEffects, ReplayGain, ChannelProcessor, OutputProfiles, UsbBitPerfect | B01-B16, S03 |
| ui/ | AppNavHost, PlayerViewModel | navigation |
| ui/theme/ | Color, Type, Shape, Theme, ArtworkColors | U02 |
| ui/glass/ | GlassSurface, GlassTier, LiquidGlass | U01 |
| ui/component/ | SongRow, ArtCard, MiniPlayer, Dock, SeekBar, FastScroller, SelectionBar, SortSheet, EmptyState, Gestures, Visualizer | L07, L08, L10, U06, U07 |
| ui/onboarding/ | OnboardingScreen | first run |
| ui/home/ | HomeScreen, HomeViewModel, HomeSections | docs/03 |
| ui/songs/ | SongsScreen, SongsViewModel | L06 |
| ui/folders/ | FoldersScreen, FoldersViewModel | L02, L03 |
| ui/library/ | LibraryScreen, AlbumScreen, ArtistScreen, GroupScreen, PlaylistScreen, SmartEditor, LibraryViewModel | L05, O01-O05 |
| ui/search/ | SearchScreen, SearchViewModel | L09 |
| ui/player/ | NowPlayingScreen, PlayerStyles, QueueSheet, LyricsView, LyricsEditor, TimerSheet, EqScreen, DrivingMode | T01-T03, U05, U08 |
| ui/settings/ | SettingsScreen, SettingsSections, SettingsSearch, GlassLab, LayoutEditor, GestureEditor, BackupScreen, AboutScreen, CrashLogScreen | U03, U04, S08 |
| ui/tools/ | TagEditorScreen, DuplicatesScreen, HealthScreen, StatsScreen, RecapShare | L12, L13, S06 |
| widget/ | MiniWidget, SquareWidget, WideWidget, WidgetActions, QuickTile | S01, S02 |

Resources: values, values-hi, values-pa (strings); values/themes.xml; font/ (Anek files if supplied, else system font); drawable/ (icons, launcher layers); xml/ (widget info, shortcuts, automotive_app_desc, file_paths, backup rules).
Tests in app/src/test and app/src/androidTest: queue and shuffle, LRC, M3U, smart rules, settings defaults, DAO, migrations.

## Writing order (one continuous run)
Gradle and manifest → data → playback → theme and glass → components → screens → widgets and tools → translations → tests → APK.

## Build the APK
The starter's GitHub Actions workflow runs the tests, then builds. Push, read the log, fix, repeat until green.

For a signed release APK, the owner makes a key once:

    keytool -genkeypair -v -keystore music.jks -keyalg RSA -keysize 2048 -validity 10000 -alias music
    base64 -w0 music.jks

Add GitHub Secrets KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD (the key password is the same as the store password). Keep music.jks safe and never commit it. Without the secrets, the workflow builds a debug APK.

The APK is in the run's Artifacts, named music-apk.

## Done means
1. Actions is green, including tests.
2. A signed release APK (R8 on) is produced and installs.
3. Every feature ID is listed in docs/PROGRESS.md with its files and how it was checked: tested, or "needs phone test".
4. Every case in docs/07 is handled.
5. No TODOs, stubs, dead buttons or INTERNET permission in the merged manifest.
