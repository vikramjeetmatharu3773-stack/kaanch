package com.zonehunterx.kaanch.data.repo

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.db.FolderRuleEntity
import com.zonehunterx.kaanch.data.db.MusicDatabase
import com.zonehunterx.kaanch.data.db.PlaylistDao
import com.zonehunterx.kaanch.data.db.SongDao
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.db.SongTagEntity
import com.zonehunterx.kaanch.data.db.SongUserEntity
import com.zonehunterx.kaanch.data.db.StatsDao
import com.zonehunterx.kaanch.data.db.TagEntity
import com.zonehunterx.kaanch.data.media.FolderScanner
import com.zonehunterx.kaanch.data.media.MediaStoreScanner
import com.zonehunterx.kaanch.data.media.ScanFilters
import com.zonehunterx.kaanch.data.media.ScanResult
import com.zonehunterx.kaanch.data.media.TagEdits
import com.zonehunterx.kaanch.data.prefs.SettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean

data class ScanState(
    val running: Boolean = false,
    val processed: Int = 0,
    val result: ScanResult? = null,
    val error: String? = null
)

/** Owns the library: scanning, folder rules, favourites/ratings, tags and scan progress. */
class LibraryRepository(
    private val context: Context,
    private val db: MusicDatabase,
    private val settingsStore: SettingsStore,
    private val scope: CoroutineScope
) {
    val songDao: SongDao = db.songDao()
    val playlistDao: PlaylistDao = db.playlistDao()
    val statsDao: StatsDao = db.statsDao()

    val songs: StateFlow<List<SongEntity>> = songDao.observePresent()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())
    val allSongs: StateFlow<List<SongEntity>> = songDao.observeAll()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())
    val users: StateFlow<List<SongUserEntity>> = songDao.observeUsers()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())
    val rules: StateFlow<List<FolderRuleEntity>> = playlistDao.observeFolderRules()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())
    val tags: StateFlow<List<TagEntity>> = playlistDao.observeTags()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())
    val songTags: StateFlow<List<SongTagEntity>> = playlistDao.observeSongTags()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())
    val playCounts: StateFlow<Map<String, Int>> = statsDao.observePlayCounts()
        .map { SmartPlaylistEngine.mapPlays(it) }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    private val _scanState = MutableStateFlow(ScanState())
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    private val scanMutex = Mutex()
    private val cancelRequested = AtomicBoolean(false)
    private var scanJob: Job? = null

    fun triggerScan() {
        scanJob?.cancel()
        cancelRequested.set(false)
        scanJob = scope.launch(AppDispatchers.io) { runScan() }
    }

    fun cancelScan() {
        cancelRequested.set(true)
        scanJob?.cancel()
    }

    /** Runs one scan to completion; calls block so tests and tools can await the result. */
    suspend fun runScan(): ScanResult = scanMutex.withLock {
        cancelRequested.set(false)
        _scanState.value = ScanState(running = true)
        val settings = runCatching { settingsStore.current() }.getOrNull()
        val rules = playlistDao.getFolderRules()
        val candidates = rules.map { it.uri to it.include }
        val filters = if (settings != null) ScanFilters.from(settings, candidates) else ScanFilters(
            mode = "all", minDurationMs = 0L, minSizeBytes = 0L, includeFolders = emptyList(), excludeFolders = emptyList()
        )
        val onProgress: (Int) -> Unit = { n -> _scanState.value = _scanState.value.copy(processed = n) }
        try {
            val result = if (filters.mode == "folders") {
                songDao.markMissingMediaStore()
                val trees = rules.filter { it.include }.map { it.uri }
                if (trees.isEmpty()) ScanResult(total = 0) else {
                    FolderScanner(context, songDao).scan(trees, filters, onProgress) { !cancelRequested.get() }
                }
            } else {
                songDao.markMissingSaf()
                MediaStoreScanner(context, songDao).scan(filters, onProgress) { !cancelRequested.get() }
            }
            _scanState.value = ScanState(running = false, processed = result.total, result = result, error = result.error)
            result
        } catch (e: CancellationException) {
            _scanState.value = ScanState(running = false, error = "cancelled")
            throw e
        } catch (t: Throwable) {
            CrashLog.log("LibraryRepository", "Scan failed", t)
            _scanState.value = ScanState(running = false, error = t.message ?: "scan_failed")
            ScanResult(error = t.message ?: "scan_failed")
        }
    }

    // ---- Folder rules ----
    fun folderDisplayName(uri: String): String = ScanFilters.folderDisplayName(uri)

    private fun persistPermission(uri: String) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                Uri.parse(uri),
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }.onFailure { CrashLog.log("LibraryRepository", "Persist permission failed for $uri", it) }
    }

    suspend fun addFolderRule(uri: String, include: Boolean) {
        persistPermission(uri)
        playlistDao.insertFolderRule(FolderRuleEntity(uri = uri, include = include))
    }

    suspend fun addFolderRules(uris: List<String>, include: Boolean) {
        uris.forEach { persistPermission(it) }
        playlistDao.insertFolderRules(uris.map { FolderRuleEntity(uri = it, include = include) })
    }

    suspend fun removeFolderRule(rule: FolderRuleEntity) {
        playlistDao.deleteFolderRule(rule)
    }

    suspend fun replaceFolderRules(rules: List<FolderRuleEntity>) = playlistDao.replaceFolderRules(rules)

    // ---- Favourites / ratings ----
    suspend fun setFavorite(key: String, favorite: Boolean) {
        songDao.ensureUser(key)
        songDao.setFavorite(key, favorite)
    }

    suspend fun toggleFavorite(key: String): Boolean {
        songDao.ensureUser(key)
        val current = songDao.getUser(key)?.favorite ?: false
        val next = !current
        songDao.setFavorite(key, next)
        return next
    }

    suspend fun setRating(key: String, rating: Int) {
        songDao.ensureUser(key)
        songDao.setRating(key, rating.coerceIn(0, 5))
    }

    suspend fun setLyricsOffset(key: String, offsetMs: Long) {
        songDao.ensureUser(key)
        songDao.setLyricsOffset(key, offsetMs)
    }

    suspend fun setResume(key: String, resumeMs: Long) {
        songDao.ensureUser(key)
        songDao.setResume(key, resumeMs)
    }

    // ---- Tags and user tags ----
    suspend fun createTag(name: String): Long {
        val clean = name.trim()
        if (clean.isEmpty()) return 0L
        playlistDao.insertTag(TagEntity(name = clean))
        return playlistDao.findTagId(clean) ?: 0L
    }

    suspend fun addTagToSongs(tagId: Long, keys: List<String>) {
        keys.forEach { playlistDao.addSongTag(SongTagEntity(songKey = it, tagId = tagId)) }
    }

    suspend fun removeTagFromSong(songKey: String, tagId: Long) = playlistDao.removeSongTag(songKey, tagId)

    suspend fun deleteTag(tagId: Long) {
        playlistDao.deleteTagRefs(tagId)
        playlistDao.deleteTag(tagId)
    }

    suspend fun songKeysForTag(tagId: Long): Set<String> =
        playlistDao.getSongTags().filter { it.tagId == tagId }.map { it.songKey }.toSet()

    suspend fun applyTagEdits(songs: List<SongEntity>, edits: TagEdits, editedKeys: List<String>) {
        val edited = songs.filter { it.key in editedKeys }
        edited.forEach { song ->
            songDao.updateTags(
                key = song.key,
                title = edits.title ?: song.title,
                artist = edits.artist ?: song.artist,
                album = edits.album ?: song.album,
                albumArtist = edits.albumArtist ?: song.albumArtist,
                genre = edits.genre ?: song.genre,
                composer = edits.composer ?: song.composer,
                year = edits.year ?: song.year,
                track = edits.track ?: song.track,
                disc = edits.disc ?: song.disc
            )
        }
    }

    suspend fun markGone(song: SongEntity) {
        songDao.markMissingByUri(song.uri)
    }
}
