package com.zonehunterx.kaanch.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.prefs.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Equalizer, bass boost, virtualizer and loudness enhancer bound to the player's audio session. */
class AudioEffects(sessionId: Int) {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudness: LoudnessEnhancer? = null
    private val _available = MutableStateFlow(false)
    val available: StateFlow<Boolean> = _available.asStateFlow()

    init {
        runCatching { Equalizer(0, sessionId) }.onSuccess {
            equalizer = it
            _available.value = true
        }.onFailure { CrashLog.log("AudioEffects", "Equalizer unavailable", it) }
        runCatching { BassBoost(0, sessionId) }.onSuccess { bassBoost = it }
        runCatching { Virtualizer(0, sessionId) }.onSuccess { virtualizer = it }
        runCatching { LoudnessEnhancer(sessionId) }.onSuccess { loudness = it }
    }

    fun apply(settings: Settings) {
        val eq = equalizer ?: return
        runCatching {
            val enabled = settings.bool("audio.eqEnabled")
            eq.enabled = enabled
            if (enabled) {
                val range = eq.bandLevelRange
                val min = range[0].toInt()
                val max = range[1].toInt()
                val custom = settings.str("audio.eqBands").split(',').mapNotNull { it.trim().toIntOrNull() }
                val bands = eq.numberOfBands.toInt()
                if (custom.isNotEmpty()) {
                    for (i in 0 until bands) {
                        val level = (custom.getOrNull(i) ?: 0).coerceIn(min, max)
                        eq.setBandLevel(i.toShort(), level.toShort())
                    }
                } else {
                    val preset = settings.str("audio.eqPreset").lowercase()
                    val curve = curveFor(preset, bands)
                    for (i in 0 until bands) {
                        val level = (min + ((max - min) * (curve.getOrNull(i) ?: 0f) + 1f) / 2f).toInt().coerceIn(min, max)
                        eq.setBandLevel(i.toShort(), level.toShort())
                    }
                }
            }
        }.onFailure { CrashLog.log("AudioEffects", "Equalizer apply failed", it) }

        runCatching {
            val value = settings.int("audio.bass")
            bassBoost?.let { it.enabled = value > 0; it.setStrength(value.coerceIn(0, 1000).toShort()) }
        }.onFailure { CrashLog.log("AudioEffects", "BassBoost apply failed", it) }
        runCatching {
            val value = settings.int("audio.virtualizer")
            virtualizer?.let { it.enabled = value > 0; it.setStrength(value.coerceIn(0, 1000).toShort()) }
        }.onFailure { CrashLog.log("AudioEffects", "Virtualizer apply failed", it) }
        runCatching {
            val value = settings.int("audio.loudness")
            loudness?.let { it.setTargetGain(value.coerceIn(0, 1500)); it.enabled = value > 0 }
        }.onFailure { CrashLog.log("AudioEffects", "LoudnessEnhancer apply failed", it) }
    }

    private fun curveFor(preset: String, bands: Int): List<Float> {
        if (bands <= 0) return emptyList()
        return List(bands) { i ->
            val x = (i.toFloat() / (bands - 1).coerceAtLeast(1)) * 2f - 1f
            when (preset) {
                "bass" -> when { x < 0f -> 0.9f; else -> -0.2f }
                "treble" -> when { x > 0f -> 0.8f; else -> -0.2f }
                "vocal" -> 0.7f * (1f - kotlin.math.abs(x) * 0.8f) - 0.1f
                "rock" -> 0.5f * kotlin.math.sin(x * 3.14159f) + 0.15f * x
                "pop" -> 0.35f - 0.5f * x * x
                "jazz" -> 0.4f * kotlin.math.sin(x * 3.14159f + 0.4f)
                "classical" -> -0.25f * x
                "flat", "device" -> 0f
                else -> 0f
            }.coerceIn(-1f, 1f)
        }
    }

    fun release() {
        listOfNotNull(equalizer, bassBoost, virtualizer, loudness).forEach { effect ->
            runCatching { effect.enabled = false; effect.release() }
        }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudness = null
        _available.value = false
    }
}
