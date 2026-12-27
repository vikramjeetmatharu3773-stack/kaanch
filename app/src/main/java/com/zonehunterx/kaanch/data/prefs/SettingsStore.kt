package com.zonehunterx.kaanch.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.musicDataStore: DataStore<Preferences> by preferencesDataStore(name = "music_settings")

/** All app preferences live in one DataStore file. Every setting is stored as a string. */
class SettingsStore(private val context: Context) {

    val raw: Flow<Map<String, String>> = context.musicDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> prefs.asMap().entries.mapNotNull { (k, v) -> v?.let { k.name to it.toString() } }.toMap() }

    val settings: Flow<Settings> = raw.map { Settings(it) }

    suspend fun current(): Settings = settings.first()

    suspend fun set(key: String, value: String) {
        context.musicDataStore.edit { it[stringPreferencesKey(key)] = value }
    }

    suspend fun setBool(key: String, value: Boolean) = set(key, value.toString())

    suspend fun setFloat(key: String, value: Float) {
        val text = if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
        set(key, text)
    }

    suspend fun resetSection(section: SettingSection) {
        context.musicDataStore.edit { prefs ->
            SettingsSpec.sectionDefs(section).forEach { prefs.remove(stringPreferencesKey(it.key)) }
            SettingsSpec.sectionHiddenDefs(section).forEach { prefs.remove(stringPreferencesKey(it.key)) }
        }
    }

    suspend fun resetAll() {
        context.musicDataStore.edit { prefs ->
            SettingsSpec.defs.forEach { def -> prefs.remove(stringPreferencesKey(def.key)) }
        }
    }

    /** Restores raw key/value pairs (used by backup import). Only known settings are applied. */
    suspend fun restore(values: Map<String, String>) {
        context.musicDataStore.edit { prefs ->
            values.forEach { (key, value) ->
                if (key != PRESETS_KEY && key != PROFILES_KEY && !key.startsWith("queue.")) {
                    prefs[stringPreferencesKey(key)] = value
                }
            }
        }
    }

    companion object {
        const val PRESETS_KEY = "glass.presets"
        const val PROFILES_KEY = "audio.profiles"
        const val ONBOARDING_KEY = "ui.onboardingDone"
    }
}
