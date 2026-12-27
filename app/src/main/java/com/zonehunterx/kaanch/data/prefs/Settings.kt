package com.zonehunterx.kaanch.data.prefs

import androidx.annotation.StringRes
import com.zonehunterx.kaanch.R

enum class SettingSection(val titleRes: Int) {
    APPEARANCE(R.string.set_section_appearance),
    GLASS(R.string.set_section_glass),
    MOTION(R.string.set_section_motion),
    LAYOUT(R.string.set_section_layout),
    LIBRARY(R.string.set_section_library),
    PLAYBACK(R.string.set_section_playback),
    AUDIO(R.string.set_section_audio),
    LYRICS(R.string.set_section_lyrics),
    GESTURES(R.string.set_section_gestures),
    PRIVACY(R.string.set_section_privacy)
}

enum class SettingKind { TOGGLE, CHOICE, SLIDER, MULTI, TEXT }

data class SettingDef(
    val key: String,
    val defaultValue: String,
    val section: SettingSection,
    val kind: SettingKind,
    @StringRes val labelRes: Int,
    val choices: List<String> = emptyList(),
    val min: Float = 0f,
    val max: Float = 1f,
    val step: Float = 1f,
    val hidden: Boolean = false,
    val choiceLabelRes: Int = 0
)

/** Every stored setting with its default from docs/04-SETTINGS.md. */
object SettingsSpec {
    private fun choice(key: String, def: String, section: SettingSection, label: Int, vararg choices: String, choiceLabel: Int = 0, hidden: Boolean = false) =
        SettingDef(key, def, section, SettingKind.CHOICE, label, choices.toList(), hidden = hidden, choiceLabelRes = choiceLabel)

    private fun toggle(key: String, def: Boolean, section: SettingSection, label: Int, hidden: Boolean = false) =
        SettingDef(key, def.toString(), section, SettingKind.TOGGLE, label, hidden = hidden)

    private fun slider(key: String, def: Float, section: SettingSection, label: Int, min: Float, max: Float, step: Float, hidden: Boolean = false) =
        SettingDef(key, formatNumber(def), section, SettingKind.SLIDER, label, min = min, max = max, step = step, hidden = hidden)

    private fun multi(key: String, def: String, section: SettingSection, label: Int, vararg choices: String) =
        SettingDef(key, def, section, SettingKind.MULTI, label, choices.toList())

    private fun text(key: String, def: String, section: SettingSection, label: Int, hidden: Boolean = false) =
        SettingDef(key, def, section, SettingKind.TEXT, label, hidden = hidden)

    private fun formatNumber(value: Float): String =
        if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()

    val defs: List<SettingDef> = listOf(
        // Appearance
        choice("theme.mode", "system", SettingSection.APPEARANCE, R.string.set_theme_mode, "system", "light", "dark", "amoled", choiceLabel = R.string.opt_theme_mode),
        choice("theme.colorSource", "artwork", SettingSection.APPEARANCE, R.string.set_theme_color_source, "artwork", "wallpaper", "preset", "custom", choiceLabel = R.string.opt_color_source),
        text("theme.accent", "#F5A524", SettingSection.APPEARANCE, R.string.set_theme_accent),
        choice("theme.font", "anek", SettingSection.APPEARANCE, R.string.set_theme_font, "anek", "system", choiceLabel = R.string.opt_font),
        slider("theme.textScale", 1.0f, SettingSection.APPEARANCE, R.string.set_theme_text_scale, 0.85f, 1.4f, 0.05f),
        slider("theme.corner", 24f, SettingSection.APPEARANCE, R.string.set_theme_corner, 0f, 32f, 1f),
        choice("theme.density", "comfortable", SettingSection.APPEARANCE, R.string.set_theme_density, "compact", "comfortable", "large", choiceLabel = R.string.opt_density),
        // Glass
        choice("glass.tier", "auto", SettingSection.GLASS, R.string.set_glass_tier, "auto", "liquid", "frosted", "solid", choiceLabel = R.string.opt_glass_tier),
        slider("glass.blur", 18f, SettingSection.GLASS, R.string.set_glass_blur, 0f, 40f, 1f),
        slider("glass.refraction", 16f, SettingSection.GLASS, R.string.set_glass_refraction, 0f, 40f, 1f),
        slider("glass.tintAlpha", 0.18f, SettingSection.GLASS, R.string.set_glass_tint_alpha, 0f, 0.8f, 0.02f),
        toggle("glass.highlight", true, SettingSection.GLASS, R.string.set_glass_highlight),
        toggle("glass.apply.miniPlayer", true, SettingSection.GLASS, R.string.set_glass_apply_mini),
        toggle("glass.apply.dock", true, SettingSection.GLASS, R.string.set_glass_apply_dock),
        toggle("glass.apply.sheets", true, SettingSection.GLASS, R.string.set_glass_apply_sheets),
        toggle("glass.offOnBatterySaver", true, SettingSection.GLASS, R.string.set_glass_battery_saver),
        // Motion
        choice("motion.level", "full", SettingSection.MOTION, R.string.set_motion_level, "full", "reduced", "off", choiceLabel = R.string.opt_motion_level),
        toggle("motion.haptics", true, SettingSection.MOTION, R.string.set_motion_haptics),
        choice("motion.keepScreenOn", "false", SettingSection.MOTION, R.string.set_motion_keep_screen_on, "false", "player", "lyrics", choiceLabel = R.string.opt_keep_screen_on),
        // Layout
        multi("home.sections", "chips,carousel,playlists,recent", SettingSection.LAYOUT, R.string.set_home_sections, "chips", "carousel", "playlists", "recent"),
        toggle("home.greeting", true, SettingSection.LAYOUT, R.string.set_home_greeting),
        multi("nav.tabs", "home,songs,folders,library", SettingSection.LAYOUT, R.string.set_nav_tabs, "home", "songs", "folders", "library"),
        choice("nav.startTab", "home", SettingSection.LAYOUT, R.string.set_nav_start_tab, "home", "songs", "folders", "library", choiceLabel = R.string.opt_tabs),
        choice("player.style", "artwork", SettingSection.LAYOUT, R.string.set_player_style, "artwork", "vinyl", "lyrics", "minimal", choiceLabel = R.string.opt_player_style),
        multi("player.buttons", "lyrics,queue,timer,eq", SettingSection.LAYOUT, R.string.set_player_buttons, "lyrics", "queue", "timer", "eq"),
        toggle("list.showArt", true, SettingSection.LAYOUT, R.string.set_list_show_art),
        toggle("list.showDuration", true, SettingSection.LAYOUT, R.string.set_list_show_duration),
        toggle("list.showFileInfo", false, SettingSection.LAYOUT, R.string.set_list_show_file_info),
        slider("list.gridColumns", 2f, SettingSection.LAYOUT, R.string.set_list_grid_columns, 2f, 5f, 1f),
        // Library
        choice("scan.mode", "all", SettingSection.LIBRARY, R.string.set_scan_mode, "all", "folders", choiceLabel = R.string.opt_scan_mode),
        slider("scan.minSeconds", 30f, SettingSection.LIBRARY, R.string.set_scan_min_seconds, 0f, 300f, 1f),
        slider("scan.minKB", 0f, SettingSection.LIBRARY, R.string.set_scan_min_kb, 0f, 2500f, 50f),
        toggle("scan.onLaunch", true, SettingSection.LIBRARY, R.string.set_scan_on_launch),
        toggle("tags.splitEnabled", false, SettingSection.LIBRARY, R.string.set_tags_split_enabled),
        text("tags.artistSeparators", ";|/|&", SettingSection.LIBRARY, R.string.set_tags_artist_separators),
        text("tags.splitExceptions", "", SettingSection.LIBRARY, R.string.set_tags_split_exceptions),
        toggle("tags.ignoreThe", true, SettingSection.LIBRARY, R.string.set_tags_ignore_the),
        // Playback
        toggle("play.restoreQueue", true, SettingSection.PLAYBACK, R.string.set_play_restore_queue),
        toggle("play.autoStartOnHeadset", false, SettingSection.PLAYBACK, R.string.set_play_auto_start_headset),
        toggle("play.pauseOnUnplug", true, SettingSection.PLAYBACK, R.string.set_play_pause_on_unplug),
        toggle("play.resumeAfterCall", true, SettingSection.PLAYBACK, R.string.set_play_resume_after_call),
        toggle("play.duckForNotifications", true, SettingSection.PLAYBACK, R.string.set_play_duck_for_notifications),
        toggle("play.stopOnAppSwipe", false, SettingSection.PLAYBACK, R.string.set_play_stop_on_app_swipe),
        slider("play.previousRestartsAfterSec", 3f, SettingSection.PLAYBACK, R.string.set_play_previous_restart_after, 0f, 15f, 1f),
        slider("play.seekStepSec", 10f, SettingSection.PLAYBACK, R.string.set_play_seek_step, 5f, 60f, 5f),
        toggle("play.gapless", true, SettingSection.PLAYBACK, R.string.set_play_gapless),
        slider("play.fadeMs", 200f, SettingSection.PLAYBACK, R.string.set_play_fade_ms, 0f, 2000f, 50f),
        slider("play.crossfadeSec", 0f, SettingSection.PLAYBACK, R.string.set_play_crossfade_sec, 0f, 12f, 1f),
        slider("play.longFileResumeMin", 20f, SettingSection.PLAYBACK, R.string.set_play_long_file_resume_min, 0f, 120f, 5f),
        // Audio
        slider("audio.speed", 1.0f, SettingSection.AUDIO, R.string.set_audio_speed, 0.25f, 3.0f, 0.05f),
        slider("audio.pitch", 1.0f, SettingSection.AUDIO, R.string.set_audio_pitch, 0.5f, 2.0f, 0.05f),
        toggle("audio.skipSilence", false, SettingSection.AUDIO, R.string.set_audio_skip_silence),
        toggle("audio.mono", false, SettingSection.AUDIO, R.string.set_audio_mono),
        slider("audio.balance", 0f, SettingSection.AUDIO, R.string.set_audio_balance, -1f, 1f, 0.05f),
        choice("audio.replayGain", "off", SettingSection.AUDIO, R.string.set_audio_replay_gain, "off", "track", "album", choiceLabel = R.string.opt_replay_gain),
        slider("audio.preampDb", 0f, SettingSection.AUDIO, R.string.set_audio_preamp_db, -12f, 12f, 0.5f),
        toggle("audio.eqEnabled", false, SettingSection.AUDIO, R.string.set_audio_eq_enabled),
        slider("audio.bass", 0f, SettingSection.AUDIO, R.string.set_audio_bass, 0f, 1000f, 10f),
        slider("audio.virtualizer", 0f, SettingSection.AUDIO, R.string.set_audio_virtualizer, 0f, 1000f, 10f),
        slider("audio.loudness", 0f, SettingSection.AUDIO, R.string.set_audio_loudness, 0f, 1000f, 10f),
        toggle("audio.perOutputProfiles", false, SettingSection.AUDIO, R.string.set_audio_per_output_profiles),
        toggle("audio.usbBitPerfect", false, SettingSection.AUDIO, R.string.set_audio_usb_bit_perfect),
        text("audio.eqPreset", "device", SettingSection.AUDIO, R.string.set_audio_eq_preset, hidden = true),
        text("audio.eqBands", "", SettingSection.AUDIO, R.string.set_audio_eq_bands, hidden = true),
        // Lyrics
        slider("lyrics.textSize", 22f, SettingSection.LYRICS, R.string.set_lyrics_text_size, 12f, 40f, 1f),
        choice("lyrics.align", "center", SettingSection.LYRICS, R.string.set_lyrics_align, "left", "center", choiceLabel = R.string.opt_lyrics_align),
        toggle("lyrics.preferSidecar", true, SettingSection.LYRICS, R.string.set_lyrics_prefer_sidecar),
        // Gestures and notification
        choice("gesture.miniSwipe", "skip", SettingSection.GESTURES, R.string.set_gesture_mini_swipe, "skip", "open", "none", choiceLabel = R.string.opt_gesture_mini_swipe),
        choice("gesture.rowSwipeRight", "playNext", SettingSection.GESTURES, R.string.set_gesture_row_swipe_right, "playNext", "enqueue", "favorite", "none", choiceLabel = R.string.opt_gesture_row_swipe),
        choice("gesture.rowSwipeLeft", "enqueue", SettingSection.GESTURES, R.string.set_gesture_row_swipe_left, "enqueue", "playNext", "favorite", "none", choiceLabel = R.string.opt_gesture_row_swipe),
        choice("gesture.artDoubleTap", "favorite", SettingSection.GESTURES, R.string.set_gesture_art_double_tap, "favorite", "playPause", "none", choiceLabel = R.string.opt_gesture_art_double_tap),
        choice("gesture.shake", "off", SettingSection.GESTURES, R.string.set_gesture_shake, "off", "next", "previous", choiceLabel = R.string.opt_gesture_shake),
        multi("notification.extraButtons", "shuffle,favorite", SettingSection.GESTURES, R.string.set_notification_extra_buttons, "shuffle", "favorite"),
        // Privacy, data, language
        choice("language", "system", SettingSection.PRIVACY, R.string.set_language, "system", "en", "hi", "pa", choiceLabel = R.string.opt_language),
        toggle("stats.enabled", true, SettingSection.PRIVACY, R.string.set_stats_enabled),
        slider("stats.countAfterPercent", 50f, SettingSection.PRIVACY, R.string.set_stats_count_after_percent, 0f, 100f, 5f),
        toggle("ui.onboardingDone", false, SettingSection.PRIVACY, R.string.set_onboarding_done, hidden = true)
    )

    val byKey: Map<String, SettingDef> = defs.associateBy { it.key }
    val defaults: Map<String, String> = defs.associate { it.key to it.defaultValue }

    fun def(key: String): SettingDef? = byKey[key]
    fun sectionDefs(section: SettingSection): List<SettingDef> = defs.filter { it.section == section && !it.hidden }
    fun sectionHiddenDefs(section: SettingSection): List<SettingDef> = defs.filter { it.section == section && it.hidden }
    fun defaultOf(key: String): String = byKey[key]?.defaultValue ?: ""
}

/** Immutable snapshot of all settings. Values are stored as strings in DataStore. */
data class Settings(val values: Map<String, String> = emptyMap()) {
    fun str(key: String): String = values[key] ?: SettingsSpec.defaultOf(key)
    fun bool(key: String): Boolean = str(key).toBooleanStrictOrNull() ?: false
    fun int(key: String): Int = str(key).toFloatOrNull()?.toInt() ?: 0
    fun float(key: String): Float = str(key).toFloatOrNull() ?: 0f
    fun long(key: String): Long = str(key).toLongOrNull() ?: 0L
    fun list(key: String): List<String> = str(key).split(',').map { it.trim() }.filter { it.isNotEmpty() }
    fun separators(): List<String> = str("tags.artistSeparators").split('|').map { it.trim() }.filter { it.isNotEmpty() }
    fun exceptions(): List<String> = str("tags.splitExceptions").split(',').map { it.trim() }.filter { it.isNotEmpty() }
}
