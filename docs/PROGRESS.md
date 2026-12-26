# Progress

Updated: 2026-12-26
Current card: **P0-1 — Build the starter on Actions** (IN PROGRESS: prepared, waiting for the first Actions run and the phone install check)
Next card once this passes: **P0-2 — Play test**

## Status board
| Card | Status | Evidence |
|---|---|---|
| P0-1 Build the starter on Actions | In progress — NOT verified | App name changed; static preflight only; waiting for GitHub Actions log + install result |
| P0-2 Play test | Not started | |
| P0-3 Fixed signing key | Not started | |

## P0-1 log
### Changed
- `app/src/main/res/values/strings.xml`: `app_name` changed from `Kaanch` to `Music`. That was the only user-visible "Kaanch" in `project/` (the others are package names, `Theme.Kaanch`, `KaanchTheme`, the log tag and `rootProject.name`, all kept as internal names).
- Repo layout: the contents of `project/` now sit at the repo root, next to `docs/`, `AGENTS.md` and `README.md`, as `README.md` describes. No build file was changed.

### Static preflight done on 2026-12-26 (no build ran here)
- Versions kept exactly as written and checked against upstream metadata: AGP 9.5.3, Kotlin / Compose plugin 2.4.21, Compose BOM 2026.12.00 (ui 1.13.1, foundation 1.13.1, material3 1.5.0), Media3 1.11.2, Gradle 9.9.4, activity 1.12.0, lifecycle 2.10.0, core 1.17.0, coroutines 1.10.2, guava 33.5.0-android. All exist.
- AGP 9.5 compatibility (developer.android.com): highest supported API 37, minimum Gradle 9.6.0, default JDK 17, default Build Tools 36.0.0. Starter uses compileSdk 37.2, Gradle 9.9.4, JDK 17 — consistent.
- `compileSdk { version = release(37) { minorApiLevel = 2 } }` is the documented syntax for Android 17 QPR2 (API 37.2).
- `gradle/actions/setup-gradle@v4` has a `gradle-version` input; `android-actions/setup-android@v3` accepts SDK licences by default. So the workflow is wired correctly on paper.
- Signatures used by the starter were checked in the actual 1.11.2 / 2.10.0 / 1.12.0 / material3 1.5.0 sources where those versions are newer than my training data: `MediaController.releaseFuture`, `Player.setMediaItems(list, index, positionMs)`, `MediaSession.Callback.onAddMediaItems`, `MediaSessionService.onGetSession`, `LifecycleEventEffect`, `collectAsStateWithLifecycle`, `rememberLauncherForActivityResult`. All match.

### Not verified yet (so the card is NOT done)
- The Gradle build has never been run. This workspace has no JDK, no Android SDK and no GitHub access, so the first compile still happens on GitHub Actions.
- The APK has not been installed on the phone yet.

### What makes P0-1 pass
1. Push this repo to a private GitHub repo (contents at the root, including the hidden `.github/` folder).
2. Actions -> "Build APK" -> Run workflow. Green run; artifact `kaanch-debug` downloads.
3. Install the APK on the phone. It installs and opens; launcher label, recents label and the screen heading read "Music".
4. Write the result here, then start P0-2.

## Decisions
- D1 (2026-12-26): The user-visible app name is **Music** everywhere (launcher, screens, onboarding, notification, widgets, share images). Package ID `com.zonehunterx.kaanch`, style names, log tags, Gradle `rootProject.name` and other internal names stay unchanged.
- D2 (2026-12-26): Blueprint docs stay as written (they still say "Kaanch"). Only user-visible app text says "Music".
- D3 (2026-12-26): No library versions changed before the first build. If Actions reports a version or DSL problem, fix that one error from the log.
- D4 (2026-12-26): No `org.jetbrains.kotlin.android` plugin (AGP 9 built-in Kotlin). The starter's `buildscript { classpath(libs.kotlin.gradle.plugin) }` stays for now: current Android docs allow pinning KGP that way, and 2.4.21 matches the Compose plugin.
- D5 (2026-12-26): CI keeps using `setup-gradle` with Gradle 9.9.4 because the starter zip has no Gradle wrapper. A wrapper can be added later; it is not needed for P0-1.

## Known problems in the starter (not fixed yet; each is assigned to a card)
### Build / CI
- K1: No Gradle wrapper (`gradlew`, `gradle/wrapper/`). Actions works through `gradle-version: 9.9.4`; any local build needs Gradle 9.9.4 installed. Optional fix later.
- K2: Every CI run signs the debug APK with a fresh auto-generated debug key, so a new APK will not install over an older one until P0-3 (already known in README).
- K3: The release build type turns on R8 and resource shrinking with an empty `proguard-rules.pro`. CI only builds debug, so shrinker issues (Media3, reflection) are unknown. Check with P4/release work.
- K4: `.gitignore` is minimal (no `.idea/`, `*.iml`, `.kotlin/`, `captures/`). Add those before using Android Studio; never commit the P0-3 keystore.

### App behaviour / reliability
- K5: Permission denial is a dead end. After a permanent denial the "Allow" button does nothing: no explanation, no "open settings", no "choose a folder instead" (03 first run, 07 table row 1). Card: P1-1 and the onboarding card; folder choice lands in P2-3.
- K6: `PlayerViewModel` swallows controller connection failures (`runCatching { get() }.onSuccess {}`): no log, no error UI, no `onDisconnected` handling. If the session cannot start, Play silently does nothing. Card: P1-1 / P1-4.
- K7: Rotation or locale change re-runs `LaunchedEffect(granted)` -> `scan()` -> `loading = true`, which replaces the list with a spinner and loses the scroll position. Card: P2-1.
- K8: Scan failures are swallowed and returned as an empty list, so a scan error looks like "No songs found." No error state or retry. Card: P2-1.
- K9: Bad files are skipped silently (up to 5 in a row); the user never sees "Can't play this file. Skipped to the next one." and after 5 failures playback just stops. Card: P1-4 / P2.
- K10: Hard-coded English user-visible strings in `SongRepository.kt` ("Unknown title", "Unknown artist", "Unknown album") break AGENTS rule 9. Card: P2-1.
- K11: `play()` sends at most 500 items starting 100 before the tapped song, and nothing tops up the window near its end yet (05-ARCHITECTURE wants top-up from QueueStore in P3). `SongRepository` also hard-codes the 30 s minimum instead of a setting. Cards: P2-3, P3-1, P3-3.
- K12: The MediaStore query requires `IS_MUSIC != 0`, so voice recordings or lectures not flagged as music do not show in all-mode. Folder mode (P2-3) covers them by design; keep this in mind during P0-2.
- K13: `android:allowBackup="true"` lets Android cloud-backup app data, which conflicts with "no data leaves your phone". Plan: set it to `false` in P1-1 and rely on the local `.kaanch` export (P6).

### Design gaps (expected in a starter; handled from P1-2 / P4)
- K14: `GlassSurface` hard-codes 32 dp corners and 0.96 alpha; no theme token yet (P4).
- K15: The theme leaves Material 3 `surfaceVariant`, `onSurfaceVariant` and `outline` at baseline values, so secondary text and borders are not from the blueprint palette (P4-1).
- K16: The mini player uses text buttons ("Play / Pause / Next") with no artwork or progress; the empty state text is shorter than the blueprint copy; no dock, no icons; no designed error states (P1-2 to P4).
- K17: No tests or test dependencies yet (07-RELIABILITY). Add unit tests from P1-1 onward.

## Next
- P0-2 Play test, only after P0-1 is green and the APK installs: songs list, play, screen off, notification pause/next, unplug pauses.
- Then P0-3 fixed signing key before any further daily installs.
