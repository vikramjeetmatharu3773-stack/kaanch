package com.zonehunterx.kaanch.data.repo

import android.content.Context
import android.net.Uri
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.db.MusicDatabase
import com.zonehunterx.kaanch.data.db.PlaylistEntity
import com.zonehunterx.kaanch.data.db.PlaylistItemEntity
import com.zonehunterx.kaanch.data.db.SongEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

data class M3uImportResult(val playlistId: Long, val total: Int, val matched: Int)

/** Playlists (manual and smart), tags helpers and M3U import/export. */
class PlaylistRepository(
    private val context: Context,
    private val db: MusicDatabase,
    private val library: LibraryRepository,
    private val scope: CoroutineScope
) {
    private val playlistDao = db.playlistDao()
    private val songDao = db.songDao()
    private val statsDao = db.statsDao()

    val playlists: StateFlow<List<PlaylistEntity>> = playlistDao.observePlaylists()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun observePlaylist(id: Long): Flow<PlaylistEntity?> = playlistDao.observePlaylist(id)

    fun observeItems(id: Long): Flow<List<PlaylistItemEntity>> = playlistDao.observeItems(id)

    fun observePlaylistSongs(id: Long): Flow<List<SongEntity>> = combine(
        playlistDao.observeItems(id),
        library.allSongs,
        library.songs
    ) { items, all, present ->
        val byKey = all.associateBy { it.key }
        val presentKeys = present.mapTo(HashSet()) { it.key }
        items.sortedBy { it.position }.mapNotNull { item -> byKey[item.songKey]?.takeIf { it.key in presentKeys } }
    }

    fun observeSmartSongs(id: Long): Flow<List<SongEntity>> = combine(
        playlistDao.observePlaylist(id),
        library.songs,
        library.users,
        library.playCounts
    ) { playlist, songs, users, plays ->
        val rules = SmartPlaylistEngine.decode(playlist?.smartRulesJson) ?: return@combine emptyList()
        SmartPlaylistEngine.evaluate(
            songs, rules, SmartPlaylistEngine.mapUsers(users), plays, System.currentTimeMillis()
        )
    }

    suspend fun getPlaylist(id: Long): PlaylistEntity? = playlistDao.getPlaylist(id)

    suspend fun createPlaylist(name: String): Long {
        val now = System.currentTimeMillis()
        return playlistDao.insertPlaylist(PlaylistEntity(name = name.trim().ifEmpty { "Playlist" }, createdAt = now, updatedAt = now))
    }

    suspend fun createSmartPlaylist(name: String, rules: SmartRules): Long {
        val now = System.currentTimeMillis()
        return playlistDao.insertPlaylist(
            PlaylistEntity(
                name = name.trim().ifEmpty { "Smart playlist" },
                smartRulesJson = SmartPlaylistEngine.encode(rules),
                createdAt = now, updatedAt = now
            )
        )
    }

    suspend fun renamePlaylist(id: Long, name: String) {
        val playlist = playlistDao.getPlaylist(id) ?: return
        playlistDao.updatePlaylist(playlist.copy(name = name.trim().ifEmpty { playlist.name }, updatedAt = System.currentTimeMillis()))
    }

    suspend fun setCover(id: Long, coverUri: String?) {
        val playlist = playlistDao.getPlaylist(id) ?: return
        playlistDao.updatePlaylist(playlist.copy(coverUri = coverUri, updatedAt = System.currentTimeMillis()))
    }

    suspend fun updateSmartRules(id: Long, rules: SmartRules) {
        val playlist = playlistDao.getPlaylist(id) ?: return
        playlistDao.updatePlaylist(
            playlist.copy(smartRulesJson = SmartPlaylistEngine.encode(rules), updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun deletePlaylist(id: Long) {
        val playlist = playlistDao.getPlaylist(id) ?: return
        playlistDao.clearItems(id)
        playlistDao.deletePlaylist(playlist)
    }

    suspend fun duplicatePlaylist(id: Long): Long? {
        val playlist = playlistDao.getPlaylist(id) ?: return null
        val items = playlistDao.getItems(id)
        val now = System.currentTimeMillis()
        val newId = playlistDao.insertPlaylist(
            playlist.copy(
                id = 0, name = "${playlist.name} (copy)", createdAt = now, updatedAt = now
            )
        )
        playlistDao.replaceItems(newId, items.map { it.copy(id = 0, playlistId = newId) })
        return newId
    }

    suspend fun addSongs(playlistId: Long, keys: List<String>) {
        if (keys.isEmpty()) return
        val existing = playlistDao.getItems(playlistId)
        var position = (existing.maxOfOrNull { it.position } ?: -1) + 1
        val fresh = keys.map { PlaylistItemEntity(playlistId = playlistId, songKey = it, position = position++) }
        playlistDao.insertItems(fresh)
        playlistDao.getPlaylist(playlistId)?.let { playlistDao.updatePlaylist(it.copy(updatedAt = System.currentTimeMillis())) }
    }

    suspend fun removeItem(item: PlaylistItemEntity) {
        playlistDao.deleteItem(item)
        normalizePositions(item.playlistId)
    }

    suspend fun removeSong(playlistId: Long, songKey: String) {
        playlistDao.removeSong(playlistId, songKey)
        normalizePositions(playlistId)
    }

    suspend fun reorder(playlistId: Long, fromIndex: Int, toIndex: Int) {
        val items = playlistDao.getItems(playlistId).sortedBy { it.position }.toMutableList()
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) return
        val moved = items.removeAt(fromIndex)
        items.add(toIndex, moved)
        items.forEachIndexed { index, item -> playlistDao.updateItemPosition(item.id, index) }
    }

    suspend fun replaceItems(playlistId: Long, keys: List<String>) {
        playlistDao.replaceItems(
            playlistId,
            keys.mapIndexed { index, key -> PlaylistItemEntity(playlistId = playlistId, songKey = key, position = index) }
        )
    }

    suspend fun resolvePlaylistSongs(playlist: PlaylistEntity): List<SongEntity> {
        val all = songDao.getPresent()
        val rules = SmartPlaylistEngine.decode(playlist.smartRulesJson)
        if (rules != null) {
            val users = SmartPlaylistEngine.mapUsers(songDao.getUsers())
            val plays = SmartPlaylistEngine.mapPlays(statsDao.getPlayCounts())
            return SmartPlaylistEngine.evaluate(all, rules, users, plays, System.currentTimeMillis())
        }
        val byKey = all.associateBy { it.key }
        return playlistDao.getItems(playlist.id).sortedBy { it.position }.mapNotNull { byKey[it.songKey] }
    }

    suspend fun exportM3u(playlistId: Long): String? {
        val playlist = playlistDao.getPlaylist(playlistId) ?: return null
        return M3uCodec.write(resolvePlaylistSongs(playlist))
    }

    suspend fun importM3u(uri: Uri, name: String? = null): M3uImportResult? = withContext(AppDispatchers.io) {
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.onFailure { CrashLog.log("PlaylistRepository", "M3U read failed", it) }.getOrNull() ?: return@withContext null
        importM3uText(text, name)
    }

    suspend fun importM3uText(text: String, name: String? = null): M3uImportResult {
        val doc = M3uCodec.parse(text)
        val songs = songDao.getPresent()
        val resolved = doc.entries.mapNotNull { M3uCodec.resolve(it, songs) }.map { it.key }
        val id = createPlaylist(name ?: "Imported playlist")
        replaceItems(id, resolved)
        return M3uImportResult(id, doc.entries.size, resolved.size)
    }

    private suspend fun normalizePositions(playlistId: Long) {
        val items = playlistDao.getItems(playlistId).sortedBy { it.position }
        items.forEachIndexed { index, item ->
            if (item.position != index) playlistDao.updateItemPosition(item.id, index)
        }
    }

    fun suggestPlaylistName(base: String = "Playlist"): String {
        val names = playlists.value.map { it.name }.toSet()
        if (base !in names) return base
        var n = 2
        while ("$base $n" in names) n++
        return "$base $n"
    }
}
