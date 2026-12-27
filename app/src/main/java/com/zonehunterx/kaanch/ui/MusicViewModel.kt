package com.zonehunterx.kaanch.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zonehunterx.kaanch.MusicApp
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.AppLocale
import com.zonehunterx.kaanch.data.db.PlaylistEntity
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.db.SongUserEntity
import com.zonehunterx.kaanch.data.db.TagEntity
import com.zonehunterx.kaanch.data.prefs.Settings
import com.zonehunterx.kaanch.playback.PlayerUiState
import com.zonehunterx.kaanch.ui.theme.ArtworkColors
import com.zonehunterx.kaanch.ui.theme.ArtworkPalette
import kotlinx.coroutines.CoroutineScope
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Activity-scoped view model. Screens read flows and call actions here; nothing in the UI layer
 * touches ExoPlayer or does disk/database work on the main thread.
 */
class MusicViewModel(application: Application) : AndroidViewModel(application) {
    val app: Application get() = getApplication()
    val container = (application as MusicApp).container
    val scope: CoroutineScope get() = viewModelScope
    val library = container.libraryRepository
    val playlistsRepo = container.playlistRepository
    val statsRepo = container.statsRepository
    val lyricsRepo = container.lyricsRepository
    val searchRepo = container.searchRepository
    val playerConnection = container.playerConnection

    val settings: StateFlow<Settings> = container.settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings())
    val songs: StateFlow<List<SongEntity>> = library.songs
    val allSongs: StateFlow<List<SongEntity>> = library.allSongs
    val users: StateFlow<List<SongUserEntity>> = library.users
    val tags: StateFlow<List<TagEntity>> = library.tags
    val songTags = library.songTags
    val rules = library.rules
    val playlists: StateFlow<List<PlaylistEntity>> = playlistsRepo.playlists
    val playCounts: StateFlow<Map<String, Int>> = library.playCounts
    val scanState = library.scanState
    val player: StateFlow<PlayerUiState> = playerConnection.state
    val presets = container.glassPresetStore.presets

    val userMap: StateFlow<Map<String, SongUserEntity>> = users
        .map { list -> list.associateBy { it.songKey } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val songMap: StateFlow<Map<String, SongEntity>> = allSongs
        .map { list -> list.associateBy { it.key } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val tagMap: StateFlow<Map<Long, TagEntity>> = tags
        .map { list -> list.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val tagIdsBySong: StateFlow<Map<String, Set<Long>>> = songTags
        .map { list -> list.groupBy({ it.songKey }, { it.tagId }).mapValues { it.value.toSet() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Selected song keys shared between list screens, the selection bar and the tag editor. */
    val selectedKeys: MutableStateFlow<Set<String>> = MutableStateFlow(emptySet())

    /** One-shot toast messages as string resources. */
    val messages = MutableSharedFlow<Int>(extraBufferCapacity = 8)

    /** One-shot navigation requests (for shortcuts and external intents). */
    val routeEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)

    /** Per-tab list view choice: list, compact or grid. Remembered for the process lifetime. */
    val listModes: MutableStateFlow<Map<String, String>> = MutableStateFlow(emptyMap())

    fun setListMode(tab: String, mode: String) {
        listModes.value = listModes.value + (tab to mode)
    }

    val artworkPalette: MutableStateFlow<ArtworkPalette?> = MutableStateFlow(null)
    val recreateTick: MutableStateFlow<Int> = MutableStateFlow(0)
    private val _externalPending = MutableStateFlow(false)
    val externalPending: StateFlow<Boolean> = _externalPending.asStateFlow()

    init {
        viewModelScope.launch {
            snapshotFlow { player.value.currentKey }.distinctUntilChanged().collectLatest { key ->
                artworkPalette.value = null
                if (key == null) return@collectLatest
                val song = withContext(AppDispatchers.io) {
                    runCatching { library.songDao.findByKey(key) }.getOrNull()
                } ?: return@collectLatest
                val bitmap = runCatching { container.artworkLoader.loadBitmap(song) }.getOrNull() ?: return@collectLatest
                artworkPalette.value = withContext(AppDispatchers.default) {
                    runCatching { ArtworkColors.extract(bitmap) }.getOrNull()
                }
            }
        }
    }

    fun connectPlayer() = playerConnection.connect()
    fun disconnectPlayer() = playerConnection.disconnect()

    fun setSetting(key: String, value: String) {
        viewModelScope.launch { runCatching { container.settingsStore.set(key, value) } }
    }

    fun setLanguage(value: String) {
        runCatching { AppLocale.apply(app, value) }
        viewModelScope.launch {
            runCatching { container.settingsStore.set("language", value) }
            recreateTick.value = recreateTick.value + 1
        }
    }

    fun notify(messageRes: Int) {
        messages.tryEmit(messageRes)
    }

    fun navigate(route: String) {
        routeEvents.tryEmit(route)
    }

    fun toggleSelect(key: String) {
        val current = selectedKeys.value
        selectedKeys.value = if (key in current) current - key else current + key
    }

    fun setSelection(keys: Collection<String>) {
        selectedKeys.value = keys.toSet()
    }

    fun clearSelection() {
        selectedKeys.value = emptySet()
    }

    fun selectedSongs(): List<SongEntity> {
        val keys = selectedKeys.value
        return allSongs.value.filter { it.key in keys }.sortedBy { it.title.lowercase() }
    }

    fun openExternal(uri: String) {
        viewModelScope.launch {
            val song = withContext(AppDispatchers.io) { runCatching { library.songDao.findByUri(uri) }.getOrNull() }
            if (song != null && song.present) {
                playSong(song, listOf(song))
            } else {
                // Unknown file: rescan, then try once more and report if it is still not in the library.
                runCatching { withContext(AppDispatchers.io) { library.runScan() } }
                val again = withContext(AppDispatchers.io) { runCatching { library.songDao.findByUri(uri) }.getOrNull() }
                if (again != null && again.present) playSong(again, listOf(again))
                else notify(com.zonehunterx.kaanch.R.string.msg_file_not_in_library)
            }
        }
    }
}
