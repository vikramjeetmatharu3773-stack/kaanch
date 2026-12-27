package com.zonehunterx.kaanch.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.ui.MusicViewModel

/** Songs of one browse group: an album, an artist, a genre, a year, a folder... */
@Composable
fun GroupScreen(
    vm: MusicViewModel,
    field: String,
    value: String,
    onBack: () -> Unit,
    onEditTags: (List<String>) -> Unit,
    onEditLyrics: (SongEntity) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit
) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val unknown = stringResource(R.string.unknown)
    val label = SongGroups.label(field, value, unknown)
    val grouped = remember(songs, field, value, settings) {
        val raw = SongGroups.songsFor(songs, field, value, settings)
        if (field == "album") raw.sortedWith(compareBy({ it.disc }, { it.track }, { it.title.lowercase() }))
        else raw.sortedWith(compareBy({ it.title.lowercase() }, { it.artist.lowercase() }))
    }
    SongListPane(
        vm = vm,
        title = label,
        songs = grouped,
        onEditTags = onEditTags,
        onEditLyrics = onEditLyrics,
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
        onBack = onBack,
        headerArt = if (field == "album") SongGroups.artSong(grouped) else null,
        emptyTitle = stringResource(R.string.empty_list_title),
        emptyMessage = stringResource(R.string.empty_group_message)
    )
}

@Suppress("unused")
private fun unusedLabel() = R.string.unknown
