package com.zonehunterx.kaanch.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.ui.MusicViewModel

/**
 * Smart collections computed from local data only: favourites, recently added, recently played,
 * most played and never played.
 */
@Composable
fun CollectionScreen(
    vm: MusicViewModel,
    kind: String,
    onBack: () -> Unit,
    onEditTags: (List<String>) -> Unit,
    onEditLyrics: (SongEntity) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit
) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val users by vm.userMap.collectAsStateWithLifecycle()
    val plays by vm.playCounts.collectAsStateWithLifecycle()
    val events by vm.statsRepo.events.collectAsStateWithLifecycle()

    val titleRes = when (kind) {
        "favorites" -> R.string.collection_favorites
        "recently_added" -> R.string.collection_recently_added
        "recently_played" -> R.string.collection_recently_played
        "most_played" -> R.string.collection_most_played
        else -> R.string.collection_never_played
    }
    val list = remember(songs, users, plays, events, kind) {
        when (kind) {
            "favorites" -> songs.filter { users[it.key]?.favorite == true }
                .sortedWith(compareBy({ it.title.lowercase() }, { it.artist.lowercase() }))
            "recently_added" -> songs.sortedByDescending { it.dateAdded }
            "recently_played" -> {
                val lastByKey = events.groupBy { it.songKey }.mapValues { entry -> entry.value.maxOf { it.startedAt } }
                songs.filter { lastByKey.containsKey(it.key) }.sortedByDescending { lastByKey[it.key] ?: 0L }
            }
            "most_played" -> songs.filter { (plays[it.key] ?: 0) > 0 }
                .sortedWith(compareByDescending<SongEntity> { plays[it.key] ?: 0 }.thenBy { it.title.lowercase() })
            else -> songs.filter { (plays[it.key] ?: 0) == 0 }
                .sortedByDescending { it.dateAdded }
        }
    }
    val emptyMessageRes = when (kind) {
        "favorites" -> R.string.empty_favorites_message
        "recently_added" -> R.string.empty_list_message
        "recently_played" -> R.string.empty_recently_played_message
        "most_played" -> R.string.empty_most_played_message
        else -> R.string.empty_never_played_message
    }
    SongListPane(
        vm = vm,
        title = stringResource(titleRes),
        songs = list,
        onEditTags = onEditTags,
        onEditLyrics = onEditLyrics,
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
        onBack = onBack,
        subtitle = stringResource(R.string.count_songs, list.size),
        emptyTitle = stringResource(R.string.empty_list_title),
        emptyMessage = stringResource(emptyMessageRes)
    )
}
