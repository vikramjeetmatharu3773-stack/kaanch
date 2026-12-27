package com.zonehunterx.kaanch.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** One audio file. [key] is relativePath + fileName + size, stable across rescans and restores. */
@Serializable
@Entity(tableName = "song", indices = [Index("artist"), Index("album"), Index("folder"), Index("present")])
data class SongEntity(
    @PrimaryKey val key: String,
    val mediaId: Long,
    val uri: String,
    val title: String,
    val artist: String,
    val albumArtist: String,
    val album: String,
    val albumId: Long,
    val genre: String,
    val composer: String,
    val year: Int,
    val track: Int,
    val disc: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val mime: String,
    val bitrate: Int,
    val sampleRate: Int,
    val folder: String,
    val fileName: String,
    val dateAdded: Long,
    val dateModified: Long,
    val replayTrackDb: Float?,
    val replayAlbumDb: Float?,
    val present: Boolean = true
)

@Serializable
@Entity(tableName = "song_user")
data class SongUserEntity(
    @PrimaryKey val songKey: String,
    val favorite: Boolean = false,
    val rating: Int = 0,
    val lyricsOffsetMs: Long = 0,
    val resumeMs: Long = 0
)

@Serializable
@Entity(tableName = "tag", indices = [Index(value = ["name"], unique = true)])
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

@Serializable
@Entity(tableName = "song_tag", primaryKeys = ["songKey", "tagId"], indices = [Index("tagId")])
data class SongTagEntity(
    val songKey: String,
    val tagId: Long
)

@Serializable
@Entity(tableName = "playlist", indices = [Index(value = ["name"])])
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val coverUri: String? = null,
    val smartRulesJson: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
@Entity(
    tableName = "playlist_item",
    indices = [Index("playlistId", "position"), Index("songKey")]
)
data class PlaylistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val songKey: String,
    val position: Int
)

@Serializable
@Entity(tableName = "queue_item")
data class QueueItemEntity(
    @PrimaryKey val position: Int,
    val songKey: String,
    val originalPosition: Int
)

@Serializable
@Entity(tableName = "play_event", indices = [Index("songKey")])
data class PlayEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songKey: String,
    val startedAt: Long,
    val playedMs: Long,
    val completed: Boolean
)

@Serializable
@Entity(tableName = "bookmark", indices = [Index("songKey")])
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songKey: String,
    val positionMs: Long,
    val label: String
)

@Serializable
@Entity(tableName = "folder_rule", indices = [Index(value = ["uri"], unique = true)])
data class FolderRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val include: Boolean
)

/** Lightweight projection used when reconciling a scan with the database. */
data class SongKeyInfo(
    val key: String,
    val mediaId: Long,
    val uri: String,
    val present: Boolean
)

data class SongPlayCount(val songKey: String, val plays: Int, val lastPlayed: Long)

data class FolderRuleCount(val uri: String, val include: Boolean, val count: Int)
