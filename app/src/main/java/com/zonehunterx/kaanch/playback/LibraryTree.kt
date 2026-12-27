package com.zonehunterx.kaanch.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.zonehunterx.kaanch.data.db.MusicDatabase
import com.zonehunterx.kaanch.data.db.PlaylistEntity
import com.zonehunterx.kaanch.data.db.SongEntity

/** Media library tree exposed to Android Auto and other MediaBrowser clients. */
class LibraryTree(private val db: MusicDatabase) {
    private val songDao = db.songDao()
    private val playlistDao = db.playlistDao()

    private fun albumArtUri(song: SongEntity): Uri? =
        if (song.albumId > 0) Uri.parse("content://media/external/audio/albumart/${song.albumId}") else null

    private fun trackItem(song: SongEntity): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setAlbumArtist(song.albumArtist)
            .setGenre(song.genre)
            .setArtworkUri(albumArtUri(song))
            .setIsBrowsable(false)
            .setIsPlayable(true)
            .build()
        return MediaItem.Builder().setMediaId(song.key).setUri(song.uri).setMediaMetadata(metadata).build()
    }

    private fun folderItem(id: String, title: String, subtitle: String = ""): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(subtitle)
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .build()
        return MediaItem.Builder().setMediaId(id).setMediaMetadata(metadata).build()
    }

    fun rootItem(): MediaItem = folderItem(ROOT, "Music")

    suspend fun item(id: String): MediaItem? {
        if (id == ROOT) return rootItem()
        val present = songDao.getPresent()
        val byKey = present.associateBy { it.key }
        return when {
            id == SONGS -> folderItem(id, "Songs")
            id == ALBUMS -> folderItem(id, "Albums")
            id == ARTISTS -> folderItem(id, "Artists")
            id == PLAYLISTS -> folderItem(id, "Playlists")
            id == GENRES -> folderItem(id, "Genres")
            id.startsWith("album:") -> folderItem(id, id.removePrefix("album:"), "Album")
            id.startsWith("artist:") -> folderItem(id, id.removePrefix("artist:"), "Artist")
            id.startsWith("genre:") -> folderItem(id, id.removePrefix("genre:"), "Genre")
            id.startsWith("playlist:") -> {
                val pid = id.removePrefix("playlist:").toLongOrNull() ?: return null
                val playlist = playlistDao.getPlaylist(pid) ?: return null
                folderItem(id, playlist.name, "Playlist")
            }
            byKey[id] != null -> trackItem(byKey.getValue(id))
            else -> null
        }
    }

    suspend fun children(id: String): List<MediaItem> {
        val present = songDao.getPresent()
        val byKey = present.associateBy { it.key }
        return try {
            when {
                id == ROOT -> listOf(
                    folderItem(SONGS, "Songs", "${present.size} songs"),
                    folderItem(ALBUMS, "Albums"),
                    folderItem(ARTISTS, "Artists"),
                    folderItem(PLAYLISTS, "Playlists"),
                    folderItem(GENRES, "Genres")
                )
                id == SONGS -> present.take(500).map { trackItem(it) }
                id == ALBUMS -> present.filter { it.album.isNotBlank() }.distinctBy { it.album.lowercase() }
                    .take(500).map { folderItem("album:" + it.album, it.album, it.albumArtist.ifBlank { it.artist }) }
                id == ARTISTS -> present.filter { it.artist.isNotBlank() }.distinctBy { it.artist.lowercase() }
                    .sortedBy { it.artist.lowercase() }.take(500)
                    .map { folderItem("artist:" + it.artist, it.artist, "Artist") }
                id == GENRES -> present.filter { it.genre.isNotBlank() }.distinctBy { it.genre.lowercase() }
                    .sortedBy { it.genre.lowercase() }.take(200)
                    .map { folderItem("genre:" + it.genre, it.genre, "Genre") }
                id == PLAYLISTS -> playlistDao.getPlaylists().take(300)
                    .map { folderItem("playlist:" + it.id, it.name, "Playlist") }
                id.startsWith("album:") -> {
                    val album = id.removePrefix("album:")
                    present.filter { it.album.equals(album, ignoreCase = true) }
                        .sortedWith(compareBy({ it.disc }, { it.track }, { it.title.lowercase() }))
                        .take(500).map { trackItem(it) }
                }
                id.startsWith("artist:") -> {
                    val artist = id.removePrefix("artist:")
                    present.filter { it.artist.equals(artist, ignoreCase = true) || it.albumArtist.equals(artist, ignoreCase = true) }
                        .sortedWith(compareBy({ it.album.lowercase() }, { it.disc }, { it.track }, { it.title.lowercase() }))
                        .take(500).map { trackItem(it) }
                }
                id.startsWith("genre:") -> {
                    val genre = id.removePrefix("genre:")
                    present.filter { it.genre.equals(genre, ignoreCase = true) }
                        .sortedBy { it.title.lowercase() }.take(500).map { trackItem(it) }
                }
                id.startsWith("playlist:") -> {
                    val pid = id.removePrefix("playlist:").toLongOrNull() ?: return emptyList()
                    playlistDao.getItems(pid).sortedBy { it.position }
                        .mapNotNull { byKey[it.songKey] }.take(500).map { trackItem(it) }
                }
                else -> emptyList()
            }
        } catch (t: Throwable) {
            emptyList()
        }
    }

    suspend fun search(query: String): List<MediaItem> {
        val tokens = query.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        return songDao.getPresent().filter { song ->
            val hay = "${song.title} ${song.artist} ${song.album} ${song.fileName}".lowercase()
            tokens.all { hay.contains(it) }
        }.take(200).map { trackItem(it) }
    }

    suspend fun recentPlaylists(): List<PlaylistEntity> = playlistDao.getPlaylists()

    companion object {
        const val ROOT = "root"
        const val SONGS = "songs"
        const val ALBUMS = "albums"
        const val ARTISTS = "artists"
        const val PLAYLISTS = "playlists"
        const val GENRES = "genres"
    }
}
