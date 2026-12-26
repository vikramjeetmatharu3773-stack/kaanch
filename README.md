# Kaanch: local music player blueprint

"Kaanch" (glass) is a working name. Check the Play Store before you publish under it.

## What is here
| File | What it decides |
|---|---|
| AGENTS.md | Rules Hermes follows on every task |
| docs/01-PRODUCT.md | What the app is, and what it is not |
| docs/02-FEATURES.md | Every feature, with ID and phase |
| docs/03-UI-UX.md | Design system, screens, motion, gestures |
| docs/04-SETTINGS.md | Every setting and its default |
| docs/05-ARCHITECTURE.md | Code structure, playback, scanning |
| docs/06-DATA.md | Database and backup format |
| docs/07-RELIABILITY.md | Crash prevention and tests |
| docs/08-ROADMAP.md | Build order with task cards |
| project/ | Starter app: scan, list, play, background playback |

## Start
1. Make a private GitHub repo. Upload the CONTENTS of `project/` to its root (including the hidden `.github` folder), plus `docs/` and `AGENTS.md`.
2. Open the Actions tab, run "Build APK", download the APK artifact and install it.
3. If the build is red, give Hermes the first error in the log. Fix that one thing and push again.
4. When it is green and plays a song, start Phase 1 in docs/08-ROADMAP.md.

## Read this before starting
- **The starter has not been compiled.** It was written without an Android SDK. Treat the first build as Phase 0 testing.
- **No app can be promised crash free.** This plan reduces crashes with small steps, tests and a local crash log.
- **llama3.1:8b is weak for this size of app.** Use it for git, logs and small edits. Use a stronger coding model for playback, database and glass work.
- **Build on GitHub Actions, not in Termux.** The Android build tools are not made to run there.
- **Debug APKs from Actions are signed with a new key each run.** Android then refuses to update over the old one, and uninstalling loses app data. Do task P0-3 (fixed signing key) early.
- Poweramp, Musicolet, Symfonium and Auxio are strong players already. Your edge is the mix: deep customisation, glass design, fully offline, Punjabi and Hindi friendly.
