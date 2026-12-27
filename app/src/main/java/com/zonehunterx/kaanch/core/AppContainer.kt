package com.zonehunterx.kaanch.core

import android.app.Application
import androidx.room.Room
import com.zonehunterx.kaanch.data.db.ALL_MIGRATIONS
import com.zonehunterx.kaanch.data.db.MusicDatabase
import com.zonehunterx.kaanch.data.media.ArtworkLoader
import com.zonehunterx.kaanch.data.media.ChangeObserver
import com.zonehunterx.kaanch.data.media.TagEditor
import com.zonehunterx.kaanch.data.prefs.GlassPresetStore
import com.zonehunterx.kaanch.data.prefs.SettingsStore
import com.zonehunterx.kaanch.data.repo.BackupManager
import com.zonehunterx.kaanch.data.repo.HealthReportBuilder
import com.zonehunterx.kaanch.data.repo.LibraryRepository
import com.zonehunterx.kaanch.data.repo.LyricsRepository
import com.zonehunterx.kaanch.data.repo.PlaylistRepository
import com.zonehunterx.kaanch.data.repo.SearchRepository
import com.zonehunterx.kaanch.data.repo.StatsRepository
import com.zonehunterx.kaanch.playback.OutputProfiles
import com.zonehunterx.kaanch.playback.PlayerConnection
import com.zonehunterx.kaanch.playback.QueueStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/** Manual dependency injection: one container owned by the Application. */
class AppContainer(private val app: Application) {
    val appScope = CoroutineScope(SupervisorJob() + AppDispatchers.default)

    val db: MusicDatabase = Room.databaseBuilder(app, MusicDatabase::class.java, "music.db")
        .addMigrations(*ALL_MIGRATIONS)
        .build()

    val settingsStore = SettingsStore(app)
    val glassPresetStore = GlassPresetStore(settingsStore, appScope)
    val libraryRepository = LibraryRepository(app, db, settingsStore, appScope)
    val playlistRepository = PlaylistRepository(app, db, libraryRepository, appScope)
    val statsRepository = StatsRepository(db, appScope)
    val lyricsRepository = LyricsRepository(app, settingsStore)
    val searchRepository = SearchRepository(app, db, appScope)
    val artworkLoader = ArtworkLoader(app)
    val outputProfiles = OutputProfiles(app, settingsStore)
    val queueStore = QueueStore(settingsStore, db)
    val tagEditor = TagEditor(app)
    val backupManager = BackupManager(app, db, settingsStore, glassPresetStore)
    val healthReportBuilder = HealthReportBuilder(app)

    private val albumByKey = ConcurrentHashMap<String, String>()

    val playerConnection = PlayerConnection(
        context = app,
        scope = appScope,
        settingsStore = settingsStore,
        albumOf = { key -> albumByKey[key] ?: "" },
        queueStore = queueStore
    )

    val changeObserver = ChangeObserver(app) { libraryRepository.triggerScan() }

    init {
        appScope.launch {
            libraryRepository.allSongs.collect { songs ->
                albumByKey.clear()
                songs.forEach { song ->
                    albumByKey[song.key] = (song.album.ifBlank { song.artist }).lowercase()
                }
            }
        }
    }
}
