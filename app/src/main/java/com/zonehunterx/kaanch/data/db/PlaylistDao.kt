package com.zonehunterx.kaanch.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlist ORDER BY name COLLATE NOCASE")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist WHERE id = :id")
    fun observePlaylist(id: Long): Flow<PlaylistEntity?>

    @Query("SELECT * FROM playlist WHERE id = :id")
    suspend fun getPlaylist(id: Long): PlaylistEntity?

    @Query("SELECT * FROM playlist ORDER BY name COLLATE NOCASE")
    suspend fun getPlaylists(): List<PlaylistEntity>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Delete
    suspend fun deletePlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlist_item WHERE playlistId = :playlistId")
    suspend fun clearItems(playlistId: Long)

    @Query("SELECT * FROM playlist_item WHERE playlistId = :playlistId ORDER BY position")
    fun observeItems(playlistId: Long): Flow<List<PlaylistItemEntity>>

    @Query("SELECT * FROM playlist_item WHERE playlistId = :playlistId ORDER BY position")
    suspend fun getItems(playlistId: Long): List<PlaylistItemEntity>

    @Query("SELECT * FROM playlist_item ORDER BY playlistId, position")
    suspend fun getAllItems(): List<PlaylistItemEntity>

    @Insert
    suspend fun insertItem(item: PlaylistItemEntity): Long

    @Insert
    suspend fun insertItems(items: List<PlaylistItemEntity>)

    @Query("UPDATE playlist_item SET position = :position WHERE id = :id")
    suspend fun updateItemPosition(id: Long, position: Int)

    @Delete
    suspend fun deleteItem(item: PlaylistItemEntity)

    @Query("DELETE FROM playlist_item WHERE playlistId = :playlistId AND songKey = :songKey")
    suspend fun removeSong(playlistId: Long, songKey: String)

    @Transaction
    suspend fun replaceItems(playlistId: Long, items: List<PlaylistItemEntity>) {
        clearItems(playlistId)
        insertItems(items)
    }

    @Query("SELECT * FROM queue_item ORDER BY position")
    suspend fun getQueue(): List<QueueItemEntity>

    @Query("DELETE FROM queue_item")
    suspend fun clearQueue()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQueue(items: List<QueueItemEntity>)

    @Transaction
    suspend fun replaceQueue(items: List<QueueItemEntity>) {
        clearQueue()
        insertQueue(items)
    }

    @Query("SELECT * FROM tag ORDER BY name COLLATE NOCASE")
    fun observeTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tag ORDER BY name COLLATE NOCASE")
    suspend fun getTags(): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Query("SELECT id FROM tag WHERE name = :name")
    suspend fun findTagId(name: String): Long?

    @Query("SELECT * FROM song_tag")
    fun observeSongTags(): Flow<List<SongTagEntity>>

    @Query("SELECT * FROM song_tag")
    suspend fun getSongTags(): List<SongTagEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addSongTag(ref: SongTagEntity)

    @Query("DELETE FROM song_tag WHERE songKey = :songKey AND tagId = :tagId")
    suspend fun removeSongTag(songKey: String, tagId: Long)

    @Query("DELETE FROM song_tag WHERE tagId = :tagId")
    suspend fun deleteTagRefs(tagId: Long)

    @Query("DELETE FROM tag WHERE id = :tagId")
    suspend fun deleteTag(tagId: Long)

    @Query("SELECT * FROM bookmark WHERE songKey = :songKey ORDER BY positionMs")
    fun observeBookmarks(songKey: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmark ORDER BY songKey, positionMs")
    suspend fun getAllBookmarks(): List<BookmarkEntity>

    @Insert
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Delete
    suspend fun deleteBookmark(bookmark: BookmarkEntity)

    @Query("SELECT * FROM folder_rule ORDER BY id")
    fun observeFolderRules(): Flow<List<FolderRuleEntity>>

    @Query("SELECT * FROM folder_rule ORDER BY id")
    suspend fun getFolderRules(): List<FolderRuleEntity>

    @Insert
    suspend fun insertFolderRule(rule: FolderRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFolderRules(rules: List<FolderRuleEntity>)

    @Delete
    suspend fun deleteFolderRule(rule: FolderRuleEntity)

    @Transaction
    suspend fun replaceFolderRules(rules: List<FolderRuleEntity>) {
        deleteAllFolderRules()
        insertFolderRules(rules)
    }

    @Query("DELETE FROM folder_rule")
    suspend fun deleteAllFolderRules()

    @Query("DELETE FROM playlist")
    suspend fun clearPlaylists()

    @Query("DELETE FROM playlist_item")
    suspend fun clearAllItems()

    @Query("DELETE FROM tag")
    suspend fun clearTags()

    @Query("DELETE FROM song_tag")
    suspend fun clearSongTags()

    @Query("DELETE FROM bookmark")
    suspend fun clearBookmarks()
}
