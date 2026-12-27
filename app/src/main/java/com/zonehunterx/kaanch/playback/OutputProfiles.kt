package com.zonehunterx.kaanch.playback

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.prefs.Settings
import com.zonehunterx.kaanch.data.prefs.SettingsStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class AudioProfile(
    val route: String,
    val speed: Float? = null,
    val pitch: Float? = null,
    val skipSilence: Boolean? = null,
    val mono: Boolean? = null,
    val balance: Float? = null,
    val replayGain: String? = null,
    val preampDb: Float? = null,
    val eqEnabled: Boolean? = null,
    val bass: Float? = null,
    val virtualizer: Float? = null,
    val loudness: Float? = null
)

/** Per-output (speaker / wired / bluetooth / usb) audio overrides stored as JSON. */
class OutputProfiles(private val context: Context, private val settingsStore: SettingsStore) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    val routes = listOf("speaker", "wired", "bluetooth", "usb")

    fun currentRoute(): String = runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return "speaker"
        val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        when {
            devices.any { it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_ACCESSORY } -> "usb"
            devices.any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER || it.type == AudioDeviceInfo.TYPE_BLE_BROADCAST } -> "bluetooth"
            devices.any { it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES } -> "wired"
            else -> "speaker"
        }
    }.onFailure { CrashLog.log("OutputProfiles", "route detection failed", it) }.getOrDefault("speaker")

    suspend fun loadAll(): Map<String, AudioProfile> {
        val raw = readRaw() ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, AudioProfile>>(raw) }.getOrDefault(emptyMap())
    }

    private suspend fun readRaw(): String? = settingsStore.current().str(SettingsStore.PROFILES_KEY).takeIf { it.isNotBlank() }

    suspend fun saveProfile(profile: AudioProfile) {
        val all = loadAll().toMutableMap()
        all[profile.route] = profile
        settingsStore.set(SettingsStore.PROFILES_KEY, json.encodeToString(all))
    }

    suspend fun deleteProfile(route: String) {
        val all = loadAll().toMutableMap()
        all.remove(route)
        settingsStore.set(SettingsStore.PROFILES_KEY, json.encodeToString(all))
    }

    fun profileFromSettings(route: String, settings: Settings): AudioProfile = AudioProfile(
        route = route,
        speed = settings.float("audio.speed"),
        pitch = settings.float("audio.pitch"),
        skipSilence = settings.bool("audio.skipSilence"),
        mono = settings.bool("audio.mono"),
        balance = settings.float("audio.balance"),
        replayGain = settings.str("audio.replayGain"),
        preampDb = settings.float("audio.preampDb"),
        eqEnabled = settings.bool("audio.eqEnabled"),
        bass = settings.float("audio.bass"),
        virtualizer = settings.float("audio.virtualizer"),
        loudness = settings.float("audio.loudness")
    )

    suspend fun saveCurrentForOutput(settings: Settings) {
        saveProfile(profileFromSettings(currentRoute(), settings))
    }

    /** Returns settings with the active output profile applied when per-output profiles are enabled. */
    suspend fun effective(settings: Settings): Settings {
        if (!settings.bool("audio.perOutputProfiles")) return settings
        val profile = loadAll()[currentRoute()] ?: return settings
        val overrides = buildMap {
            profile.speed?.let { put("audio.speed", it.toString()) }
            profile.pitch?.let { put("audio.pitch", it.toString()) }
            profile.skipSilence?.let { put("audio.skipSilence", it.toString()) }
            profile.mono?.let { put("audio.mono", it.toString()) }
            profile.balance?.let { put("audio.balance", it.toString()) }
            profile.replayGain?.let { put("audio.replayGain", it) }
            profile.preampDb?.let { put("audio.preampDb", it.toString()) }
            profile.eqEnabled?.let { put("audio.eqEnabled", it.toString()) }
            profile.bass?.let { put("audio.bass", it.toString()) }
            profile.virtualizer?.let { put("audio.virtualizer", it.toString()) }
            profile.loudness?.let { put("audio.loudness", it.toString()) }
        }
        return Settings(settings.values + overrides)
    }
}
