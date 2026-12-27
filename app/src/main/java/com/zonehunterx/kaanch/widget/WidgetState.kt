package com.zonehunterx.kaanch.widget

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

/** Separate preferences file so widget state writes never loop into the settings collectors. */
private val Context.widgetDataStore by preferencesDataStore(name = "music_widget")

/** Last known playback state published by PlaybackService for widgets and the Quick Settings tile. */
object WidgetState {
    private val KEY_SONG = stringPreferencesKey("song_key")
    private val KEY_PLAYING = booleanPreferencesKey("playing")

    suspend fun write(context: Context, key: String?, playing: Boolean) {
        val appContext = context.applicationContext
        runCatching {
            appContext.widgetDataStore.edit { prefs ->
                if (key == null) prefs.remove(KEY_SONG) else prefs[KEY_SONG] = key
                prefs[KEY_PLAYING] = playing
            }
        }
    }

    suspend fun read(context: Context): Pair<String?, Boolean> {
        val appContext = context.applicationContext
        return runCatching {
            val prefs = appContext.widgetDataStore.data.first()
            prefs[KEY_SONG] to (prefs[KEY_PLAYING] ?: false)
        }.getOrDefault(null to false)
    }
}
