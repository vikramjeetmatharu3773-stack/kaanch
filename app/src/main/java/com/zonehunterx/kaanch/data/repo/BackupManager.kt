package com.zonehunterx.kaanch.data.repo

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.db.BookmarkEntity
import com.zonehunterx.kaanch.data.db.FolderRuleEntity
import com.zonehunterx.kaanch.data.db.MusicDatabase
import com.zonehunterx.kaanch.data.db.PlayEventEntity
import com.zonehunterx.kaanch.data.db.PlaylistEntity
import com.zonehunterx.kaanch.data.db.PlaylistItemEntity
import com.zonehunterx.kaanch.data.db.QueueItemEntity
import com.zonehunterx.kaanch.data.db.SongTagEntity
import com.zonehunterx.kaanch.data.db.SongUserEntity
import com.zonehunterx.kaanch.data.db.TagEntity
import com.zonehunterx.kaanch.data.prefs.GlassPreset
import com.zonehunterx.kaanch.data.prefs.GlassPresetStore
import com.zonehunterx.kaanch.data.prefs.SettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class BackupPlaylist(val playlist: PlaylistEntity, val items: List<PlaylistItemEntity> = emptyList())

@Serializable
data class BackupTag(val tag: TagEntity, val links: List<SongTagEntity> = emptyList())

@Serializable
data class BackupFile(
    val version: Int = 1,
    val settings: Map<String, String> = emptyMap(),
    val glassPresets: List<GlassPreset> = emptyList(),
    val playlists: List<BackupPlaylist> = emptyList(),
    val userData: List<SongUserEntity> = emptyList(),
    val tags: List<BackupTag> = emptyList(),
    val stats: List<PlayEventEntity> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val folderRules: List<FolderRuleEntity> = emptyList(),
    val queue: List<QueueItemEntity> = emptyList()
)

data class BackupOutcome(
    val success: Boolean,
    val message: String,
    val playlists: Int = 0,
    val userData: Int = 0,
    val events: Int = 0
)

/** Exports and restores the whole local state as one JSON file (.musicbackup). */
class BackupManager(
    private val context: Context,
    private val db: MusicDatabase,
    private val settingsStore: SettingsStore,
    private val glassPresets: GlassPresetStore
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

    suspend fun capture(): BackupFile {
        val raw = settingsStore.raw.first().filterKeys {
            it != SettingsStore.PRESETS_KEY && it != SettingsStore.PROFILES_KEY && !it.startsWith("queue.")
        }
        val songDao = db.songDao()
        val playlistDao = db.playlistDao()
        val playlistItems = playlistDao.getAllItems().groupBy { it.playlistId }
        val songTags = playlistDao.getSongTags().groupBy { it.tagId }
        val playlists = playlistDao.getPlaylists().map { p -> BackupPlaylist(p, playlistItems[p.id].orEmpty()) }
        val tags = playlistDao.getTags().map { t -> BackupTag(t, songTags[t.id].orEmpty()) }
        return BackupFile(
            version = 1,
            settings = raw,
            glassPresets = glassPresets.presets.value,
            playlists = playlists,
            userData = songDao.getUsers(),
            tags = tags,
            stats = db.statsDao().getEvents(),
            bookmarks = playlistDao.getAllBookmarks(),
            folderRules = playlistDao.getFolderRules(),
            queue = playlistDao.getQueue()
        )
    }

    suspend fun exportText(): String = json.encodeToString(capture())

    fun validate(text: String): BackupFile? = runCatching {
        val backup = json.decodeFromString<BackupFile>(text)
        require(backup.version == 1) { "Unsupported backup version" }
        require(backup.playlists.all { it.playlist.name.isNotBlank() && it.items.all { i -> i.position >= 0 } }) { "Invalid playlist" }
        require(backup.userData.all { it.rating in 0..5 && it.resumeMs >= 0 && it.lyricsOffsetMs in -600_000L..600_000L }) { "Invalid user data" }
        require(backup.tags.all { it.tag.name.isNotBlank() }) { "Invalid tag" }
        require(backup.stats.all { it.playedMs >= 0 }) { "Invalid stats" }
        require(backup.glassPresets.all { it.name.isNotBlank() && it.blur in 0f..40f && it.refraction in 0f..40f && it.tintAlpha in 0f..0.8f && it.corner in 0f..64f }) { "Invalid glass preset" }
        backup
    }.getOrNull()

    suspend fun exportTo(uri: Uri): Boolean = withContext(AppDispatchers.io) {
        runCatching {
            val text = exportText()
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return@runCatching false
            true
        }.onFailure { CrashLog.log("BackupManager", "Export failed", it) }.getOrDefault(false)
    }

    suspend fun importFrom(uri: Uri): BackupOutcome = withContext(AppDispatchers.io) {
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull()
        if (text == null) return@withContext BackupOutcome(false, "read_failed")
        importText(text)
    }

    suspend fun importText(text: String): BackupOutcome = withContext(AppDispatchers.io) {
        val backup = validate(text) ?: return@withContext BackupOutcome(false, "invalid_file")
        try {
            db.withTransaction {
                val songDao = db.songDao()
                val playlistDao = db.playlistDao()
                val statsDao = db.statsDao()
                playlistDao.clearAllItems()
                playlistDao.clearPlaylists()
                playlistDao.clearSongTags()
                playlistDao.clearTags()
                playlistDao.clearBookmarks()
                playlistDao.deleteAllFolderRules()
                statsDao.clear()
                songDao.clearUsers()
                playlistDao.clearQueue()

                songDao.upsertUsers(backup.userData)
                backup.tags.forEach { entry ->
                    playlistDao.insertTag(entry.tag)
                    entry.links.forEach { playlistDao.addSongTag(it) }
                }
                backup.playlists.forEach { entry ->
                    playlistDao.insertPlaylist(entry.playlist)
                    if (entry.items.isNotEmpty()) playlistDao.insertItems(entry.items)
                }
                if (backup.stats.isNotEmpty()) statsDao.insertEvents(backup.stats)
                backup.bookmarks.forEach { playlistDao.insertBookmark(it) }
                if (backup.folderRules.isNotEmpty()) playlistDao.insertFolderRules(backup.folderRules)
                if (backup.queue.isNotEmpty()) playlistDao.insertQueue(backup.queue)
            }
            settingsStore.restore(backup.settings)
            glassPresets.replaceAll(backup.glassPresets)
            BackupOutcome(true, "restored", backup.playlists.size, backup.userData.size, backup.stats.size)
        } catch (t: Throwable) {
            CrashLog.log("BackupManager", "Restore failed", t)
            BackupOutcome(false, "restore_failed")
        }
    }

    /** Writes a backup into cache/exports and returns a share intent, or null on failure. */
    suspend fun shareIntent(): Intent? = withContext(AppDispatchers.io) {
        runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "music-backup.musicbackup")
            file.writeText(exportText())
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Music backup")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.onFailure { CrashLog.log("BackupManager", "Share backup failed", it) }.getOrNull()
    }
}
