package com.zonehunterx.kaanch.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {
    @Query("SELECT * FROM song WHERE present = 1 ORDER BY title COLLATE NOCASE")
    fun observePresent(): Flow<List<SongEntity>>

    @Query("SELECT * FROM song ORDER BY title COLLATE NOCASE")
    fun observeAll(): Flow<List<SongEntity>>

    @Query("SELECT * FROM song WHERE present = 1")
    suspend fun getPresent(): List<SongEntity>

    @Query("SELECT * FROM song")
    suspend fun getAll(): List<SongEntity>

    @Query("SELECT * FROM song WHERE `key` = :key")
    suspend fun findByKey(key: String): SongEntity?

    @Query("SELECT * FROM song WHERE `key` IN (:keys)")
    suspend fun findByKeys(keys: List<String>): List<SongEntity>

    @Query("SELECT * FROM song WHERE uri = :uri LIMIT 1")
    suspend fun findByUri(uri: String): SongEntity?

    @Query("SELECT `key`, mediaId, uri, present FROM song")
    suspend fun getKeyInfo(): List<SongKeyInfo>

    @Query("SELECT COUNT(*) FROM song WHERE present = 1")
    suspend fun countPresent(): Int

    @Upsert
    suspend fun upsert(song: SongEntity)

    @Upsert
    suspend fun upsertAll(songs: List<SongEntity>)

    @Query("UPDATE song SET present = 0 WHERE `key` IN (:keys)")
    suspend fun markMissing(keys: List<String>)

    @Query("UPDATE song SET present = 1 WHERE `key` IN (:keys)")
    suspend fun markPresent(keys: List<String>)

    @Query("UPDATE song SET present = 0 WHERE mediaId > 0")
    suspend fun markMissingMediaStore()

    @Query("UPDATE song SET present = 0 WHERE mediaId = 0")
    suspend fun markMissingSaf()

    @Query("UPDATE song SET title = :title, artist = :artist, album = :album, albumArtist = :albumArtist, genre = :genre, composer = :composer, year = :year, track = :track, disc = :disc WHERE `key` = :key")
    suspend fun updateTags(key: String, title: String, artist: String, album: String, albumArtist: String, genre: String, composer: String, year: Int, track: Int, disc: Int)

    @Query("UPDATE song SET present = 0 WHERE uri = :uri")
    suspend fun markMissingByUri(uri: String)

    @Query("DELETE FROM song WHERE `key` IN (:keys)")
    suspend fun deleteByKeys(keys: List<String>)

    @Query("DELETE FROM song WHERE present = 0")
    suspend fun purgeMissing()

    @Query("SELECT * FROM song_user")
    fun observeUsers(): Flow<List<SongUserEntity>>

    @Query("DELETE FROM song_user")
    suspend fun clearUsers()

    @Query("SELECT * FROM song_user")
    suspend fun getUsers(): List<SongUserEntity>

    @Query("SELECT * FROM song_user WHERE songKey = :key")
    suspend fun getUser(key: String): SongUserEntity?

    @Upsert
    suspend fun upsertUser(user: SongUserEntity)

    @Upsert
    suspend fun upsertUsers(users: List<SongUserEntity>)

    @Query("INSERT OR IGNORE INTO song_user(songKey, favorite, rating, lyricsOffsetMs, resumeMs) VALUES (:key, 0, 0, 0, 0)")
    suspend fun ensureUser(key: String)

    @Query("UPDATE song_user SET favorite = :favorite WHERE songKey = :key")
    suspend fun setFavorite(key: String, favorite: Boolean)

    @Query("UPDATE song_user SET rating = :rating WHERE songKey = :key")
    suspend fun setRating(key: String, rating: Int)

    @Query("UPDATE song_user SET lyricsOffsetMs = :offsetMs WHERE songKey = :key")
    suspend fun setLyricsOffset(key: String, offsetMs: Long)

    @Query("UPDATE song_user SET resumeMs = :resumeMs WHERE songKey = :key")
    suspend fun setResume(key: String, resumeMs: Long)

    @Query("DELETE FROM song_user WHERE songKey IN (:keys)")
    suspend fun deleteUsers(keys: List<String>)
}
