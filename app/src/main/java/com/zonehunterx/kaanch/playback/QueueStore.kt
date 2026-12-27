package com.zonehunterx.kaanch.playback

import android.content.Context
import com.zonehunterx.kaanch.data.db.MusicDatabase
import com.zonehunterx.kaanch.data.db.QueueItemEntity
import com.zonehunterx.kaanch.data.prefs.SettingsStore

data class QueueSnapshot(
    val keys: List<String> = emptyList(),
    val index: Int = 0,
    val positionMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeat: Int = 0
)

/** Persists the playback queue rows and position/session flags (restored after process death). */
class QueueStore(private val settingsStore: SettingsStore, private val db: MusicDatabase) {
    private val playlistDao = db.playlistDao()

    suspend fun saveQueue(keys: List<String>) {
        val rows = keys.mapIndexed { index, key -> QueueItemEntity(position = index, songKey = key, originalPosition = index) }
        playlistDao.replaceQueue(rows)
    }

    suspend fun saveState(index: Int, positionMs: Long, shuffle: Boolean, repeat: Int) {
        settingsStore.set(KEY_INDEX, index.toString())
        settingsStore.set(KEY_POSITION, positionMs.coerceAtLeast(0L).toString())
        settingsStore.set(KEY_SHUFFLE, shuffle.toString())
        settingsStore.set(KEY_REPEAT, repeat.toString())
    }

    suspend fun loadSnapshot(): QueueSnapshot {
        val keys = playlistDao.getQueue().sortedBy { it.position }.map { it.songKey }
        val values = runCatching { settingsStore.current() }.getOrNull()
        return QueueSnapshot(
            keys = keys,
            index = (values?.int(KEY_INDEX) ?: 0).coerceIn(0, (keys.size - 1).coerceAtLeast(0)),
            positionMs = values?.long(KEY_POSITION) ?: 0L,
            shuffle = values?.bool(KEY_SHUFFLE) ?: false,
            repeat = (values?.int(KEY_REPEAT) ?: 0).coerceIn(0, 2)
        )
    }

    companion object {
        const val KEY_INDEX = "queue.index"
        const val KEY_POSITION = "queue.position"
        const val KEY_SHUFFLE = "queue.shuffle"
        const val KEY_REPEAT = "queue.repeat"
    }
}
