# Coding rules

1. Follow BUILD-PLAN.md and build the whole app. Do not stop between features.
2. Read all of docs/ before writing code.
3. Never invent a library version. Versions live in `gradle/libs.versions.toml`. To add one, look it up on Google Maven or Maven Central first.
4. Never upgrade versions in the same commit as a feature.
5. No file over 300 lines. Split it.
6. No `!!`. No `GlobalScope`. No disk or database work on the main thread.
7. The UI never touches ExoPlayer. It talks to MediaController only.
8. All glass goes through `GlassSurface`. No screen imports a glass library directly.
9. All text goes in `strings.xml`. All colours come from the theme.
10. Never add the INTERNET permission.
11. Never delete or rewrite a user's audio file without the system confirmation dialog.
12. Commit often. Keep docs/PROGRESS.md current.
13. If the same error fails twice, check the official docs before trying again. Record real blockers in docs/PROGRESS.md and carry on with the rest.

