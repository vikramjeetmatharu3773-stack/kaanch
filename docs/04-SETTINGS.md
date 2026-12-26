# Settings (stored in DataStore; every section has Reset)
Format: key = default (choices)

## Appearance
theme.mode = system (system, light, dark, amoled)
theme.colorSource = artwork (artwork, wallpaper, preset, custom)
theme.accent = #F5A524
theme.font = anek (anek, system)
theme.textScale = 1.0 (0.85-1.4)
theme.corner = 24 (0-32)
theme.density = comfortable (compact, comfortable, large)

## Glass
glass.tier = auto (auto, liquid, frosted, solid)
glass.blur = 18 (0-40)
glass.refraction = 16 (0-40)
glass.tintAlpha = 0.18 (0-0.8)
glass.highlight = true
glass.apply.miniPlayer / dock / sheets = true
glass.offOnBatterySaver = true

## Motion and feel
motion.level = full (full, reduced, off)
motion.haptics = true
motion.keepScreenOn = false (false, player, lyrics)

## Layout
home.sections = chips,carousel,playlists,recent (order and visibility)
home.greeting = true
nav.tabs = home,songs,folders,library
nav.startTab = home
player.style = artwork (artwork, vinyl, lyrics, minimal)
player.buttons = lyrics,queue,timer,eq
list.showArt = true
list.showDuration = true
list.showFileInfo = false
list.gridColumns = 2 (2-5)

## Library
scan.mode = all (all, folders)
scan.include = []
scan.exclude = []
scan.minSeconds = 30 (0-300)
scan.minKB = 0
scan.onLaunch = true
tags.artistSeparators = ; / &  (off until user enables)
tags.ignoreThe = true

## Playback
play.restoreQueue = true
play.autoStartOnHeadset = false
play.pauseOnUnplug = true
play.resumeAfterCall = true
play.duckForNotifications = true
play.stopOnAppSwipe = false
play.previousRestartsAfterSec = 3
play.seekStepSec = 10
play.gapless = true
play.fadeMs = 200 (0-2000)
play.crossfadeSec = 0 (0-12)
play.longFileResumeMin = 20

## Audio
audio.speed = 1.0
audio.pitch = 1.0
audio.skipSilence = false
audio.mono = false
audio.balance = 0
audio.replayGain = off (off, track, album)
audio.preampDb = 0
audio.eqEnabled = false
audio.bass = 0
audio.virtualizer = 0
audio.loudness = 0
audio.perOutputProfiles = false

## Lyrics
lyrics.textSize = 22
lyrics.align = center (left, center)
lyrics.preferSidecar = true

## Gestures and notification
gesture.miniSwipe = skip
gesture.rowSwipeRight = playNext
gesture.rowSwipeLeft = enqueue
gesture.artDoubleTap = favorite
gesture.shake = off
notification.extraButtons = shuffle,favorite

## Privacy, data, language
language = system (system, en, hi, pa)
stats.enabled = true
stats.countAfterPercent = 50
backup.export / backup.import / data.clearStats / crashLog.view
about.version / about.licences
