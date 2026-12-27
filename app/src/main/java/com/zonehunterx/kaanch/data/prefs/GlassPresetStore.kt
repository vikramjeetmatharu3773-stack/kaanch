package com.zonehunterx.kaanch.data.prefs

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class GlassPreset(
    val name: String,
    val blur: Float = 18f,
    val refraction: Float = 16f,
    val tintAlpha: Float = 0.18f,
    val highlight: Boolean = true,
    val corner: Float = 32f
)

/** Saved Glass Lab presets (stored as JSON in DataStore, exportable as a .musicglass file). */
class GlassPresetStore(
    private val settingsStore: SettingsStore,
    scope: CoroutineScope,
    private val json: Json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
) {
    private val _presets = MutableStateFlow<List<GlassPreset>>(emptyList())
    val presets: StateFlow<List<GlassPreset>> = _presets.asStateFlow()

    init {
        scope.launch {
            settingsStore.raw.collect { map -> _presets.value = decode(map[SettingsStore.PRESETS_KEY]) }
        }
    }

    private fun decode(text: String?): List<GlassPreset> {
        if (text.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<GlassPreset>>(text) }.getOrDefault(emptyList())
    }

    private suspend fun write(list: List<GlassPreset>) {
        _presets.value = list
        settingsStore.set(SettingsStore.PRESETS_KEY, json.encodeToString(list))
    }

    suspend fun save(preset: GlassPreset) {
        write(_presets.value.filterNot { it.name == preset.name } + preset)
    }

    suspend fun delete(name: String) {
        write(_presets.value.filterNot { it.name == name })
    }

    suspend fun replaceAll(list: List<GlassPreset>) {
        write(list)
    }

    fun exportText(list: List<GlassPreset> = _presets.value): String = json.encodeToString(list)

    fun parse(text: String): Result<List<GlassPreset>> = runCatching {
        json.decodeFromString<List<GlassPreset>>(text).also { require(it.isNotEmpty()) }
    }
}
