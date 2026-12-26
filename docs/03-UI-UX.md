# Design system

## Idea
Phulkari light behind glass. The base is a deep indigo cloth; marigold, rani pink and teal are the threads.
The playing artwork tints the glass. The glass mini player is the one bold element; lists stay quiet.

## Colour
| Name | Dark | Light | Use |
|---|---|---|---|
| Base | #141A33 | #EEF1F8 | background |
| Raised | #202848 | #FFFFFF | sheets, cards without glass |
| Text | #E9EDF7 | #171C33 | all text |
| Marigold | #F5A524 | #8A5300 | play, progress, selection |
| Rani | #F06292 | #B4235A | favourites |
| Teal | #4DD0BD | #00695C | folders, success |
AMOLED: Base #000000. Text on glass needs contrast 4.5:1; add a scrim when artwork is bright.

## Type
Anek family (Ek Type, open font licence): Anek Latin, Anek Gurmukhi, Anek Devanagari. Put font files in `res/font`; until then use the system font.
Sizes: 30 screen title, 20 section, 16 row title, 13 row detail, 12 minimum. Respect system font scale.

## Shape and space
Spacing 4, 8, 12, 16, 24, 32. Corners: artwork 16, cards 24, dock and mini player fully round. Touch targets 48dp or more.

## Glass tiers (chosen automatically, user can lower)
| Tier | Android | Effect |
|---|---|---|
| Liquid | 13+ | blur, edge refraction, highlight (library: io.github.kyant0:backdrop) |
| Frosted | 12 | blur and tint |
| Solid | 10-11, battery saver, reduce transparency | opaque tint and thin border |
Rules: at most 3 live glass surfaces on screen. Never put glass on every list row. Never glass over glass.

## Home
```
 Good evening                 (search) (settings)
 [All] [Chill] [Punjabi] [Workout] [Focus]   <- genre or your tags
 +------------------------+ +----
 |      big artwork       | |          swipe carousel
 |  title / artist  (play)| |
 +------------------------+ +----
 Your playlists                        See all
 [cover] [cover] [cover]
 Recently added
  o  Title                         (more)
     Artist
 +----------------------------------------+
 | (art) Title - Artist        (>)  (>>)  |  glass mini player
 +----------------------------------------+
     ( Home   Songs   Folders   Library )    glass dock
```

## Now playing
```
 (down)          Album name           (more)
          +---------------------+
          |       artwork       |   swipe = next / previous
          +---------------------+
 Title                              (heart)
 Artist
 ----------(O)-------------------   glass lens seek knob
 1:12                                3:45
    (shuffle) (prev) (PLAY) (next) (repeat)
    (lyrics)  (queue)  (timer)  (EQ)
```
Landscape and tablets: artwork left, controls right.

## Other screens
- **Folders:** breadcrumb, folder rows with song count, "play this folder", "include subfolders", "add another folder".
- **Album / artist:** artwork header that shrinks on scroll, play and shuffle, track list.
- **Queue:** bottom sheet, drag handle, swipe to remove with Undo.
- **Glass Lab:** live preview on top; sliders for blur, refraction, tint, opacity, corner, highlight; save preset.
- **Layout editor:** drag to reorder, eye to hide, "Reset".

## Gestures (defaults)
Mini player: swipe up opens, left/right skips. Song row: swipe right = play next, left = add to queue. Artwork: double tap = favourite. Every gesture also has a visible button.

## Motion
Mini player to full player: shared artwork transition, spring (damping 0.85). Press: scale 0.97. Colour change on new song: 400 ms. No looping decoration. Reduce motion = simple fades.

## First run
1. "Your music stays on this phone." -> Allow audio access.
2. "All music" or "Choose folders".
3. Pick a theme (live preview). Done.
If permission is denied: show what is missing, an "Allow" button, and "Choose a folder instead".

## Messages
- Empty library: "No songs found. Add a folder or lower the minimum length."
- Bad file: "Can't play this file. Skipped to the next one."
- Removed storage: "This song is on a card that isn't inserted."

## Icon
A round glass lens with sound grooves on indigo, marigold centre. Vector files are in project/app/src/main/res. It includes a themed (monochrome) layer.
