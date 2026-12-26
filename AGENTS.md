# Rules for Hermes (read before every task)

1. Do ONE task card from docs/08-ROADMAP.md at a time. Never start two.
2. Read the card, then only the doc sections it names.
3. Never invent a library version. Versions live in `gradle/libs.versions.toml`. To add one, look it up on Google Maven or Maven Central first.
4. Never upgrade versions in the same commit as a feature.
5. No file over 300 lines. Split it.
6. No `!!`. No `GlobalScope`. No disk or database work on the main thread.
7. The UI never touches ExoPlayer. It talks to MediaController only.
8. All glass goes through `GlassSurface`. No screen imports a glass library directly.
9. All text goes in `strings.xml`. All colours come from the theme.
10. Never add the INTERNET permission.
11. Never delete or rewrite a user's audio file without the system confirmation dialog.
12. A task is done only when: Actions build is green, the card's checks pass on the phone, and the commit message names the card ID.
13. If the same error fails twice, stop and write it in `docs/BLOCKERS.md`. Do not guess a third time.

## Agent team (run one model at a time on a phone)
| Role | Job | Prompt to give it |
|---|---|---|
| Planner | Picks the next card | "Read ROADMAP. Name the next unfinished card, the files it touches and its checks. Write no code." |
| Coder | Writes it | "Implement card <ID> only. Follow AGENTS.md. Output complete files, never fragments." |
| Reviewer | Checks it | "Review this diff against AGENTS.md and docs/07-RELIABILITY.md. List real defects only." |
| Fixer | Fixes a red build | "Fix only the first compiler error. Change as little as possible." |
