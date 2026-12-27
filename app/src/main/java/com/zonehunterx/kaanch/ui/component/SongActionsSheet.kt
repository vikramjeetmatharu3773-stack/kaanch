package com.zonehunterx.kaanch.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.PlaylistPickerDialog
import com.zonehunterx.kaanch.ui.isFavorite
import com.zonehunterx.kaanch.ui.addToPlaylist
import com.zonehunterx.kaanch.ui.addToQueueSongs
import com.zonehunterx.kaanch.ui.playNextSongs
import com.zonehunterx.kaanch.ui.playSong
import com.zonehunterx.kaanch.ui.setRingtone
import com.zonehunterx.kaanch.ui.shareSongs
import com.zonehunterx.kaanch.ui.toggleFavorite

/** Overflow menu for a single song. Every action here is also reachable by selection or swipe. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionsSheet(
    vm: MusicViewModel,
    song: SongEntity,
    queue: List<SongEntity>,
    onDismiss: () -> Unit,
    onEditTags: () -> Unit = {},
    onEditLyrics: () -> Unit = {},
    onDelete: () -> Unit = {},
    onOpenAlbum: ((String) -> Unit)? = null,
    onOpenArtist: ((String) -> Unit)? = null,
    extraLabelRes: Int? = null,
    extraIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onExtra: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var showPlaylist by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp).padding(bottom = 24.dp)) {
            Text(
                text = song.title.ifBlank { song.fileName },
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Text(
                text = song.artist.ifBlank { song.album },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Spacer(Modifier.height(10.dp))
            MenuRow(R.string.action_play_next, Icons.Rounded.QueuePlayNext) { vm.playNextSongs(listOf(song)); onDismiss() }
            MenuRow(R.string.action_add_to_queue, Icons.Rounded.QueueMusic) { vm.addToQueueSongs(listOf(song)); onDismiss() }
            MenuRow(R.string.action_add_to_playlist, Icons.Rounded.PlaylistAdd) { showPlaylist = true }
            val fav = vm.isFavorite(song.key)
            MenuRow(if (fav) R.string.action_remove_favorite else R.string.action_favorite, if (fav) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite) {
                vm.toggleFavorite(song.key)
                onDismiss()
            }
            MenuRow(R.string.action_share, Icons.Rounded.Share) { vm.shareSongs(context, listOf(song)); onDismiss() }
            MenuRow(R.string.action_set_ringtone, Icons.Rounded.Phone) { vm.setRingtone(song); onDismiss() }
            MenuRow(R.string.action_edit_tags, Icons.Rounded.Edit) { onDismiss(); onEditTags() }
            MenuRow(R.string.action_edit_lyrics, Icons.Rounded.Lyrics) { onDismiss(); onEditLyrics() }
            if (onOpenAlbum != null && song.album.isNotBlank()) {
                MenuRow(R.string.action_go_to_album, Icons.Rounded.Album) { onDismiss(); onOpenAlbum(song.album) }
            }
            if (onOpenArtist != null && song.artist.isNotBlank()) {
                MenuRow(R.string.action_go_to_artist, Icons.Rounded.Person) { onDismiss(); onOpenArtist(song.artist) }
            }
            if (extraLabelRes != null && onExtra != null) {
                MenuRow(extraLabelRes, extraIcon ?: Icons.Rounded.PlaylistAdd) { onDismiss(); onExtra() }
            }
            MenuRow(R.string.action_delete, Icons.Rounded.Delete) { onDismiss(); onDelete() }
        }
    }
    if (showPlaylist) {
        PlaylistPickerDialog(vm, listOf(song.key), onDismiss = {
            showPlaylist = false
            onDismiss()
        })
    }
}

@Composable
private fun MenuRow(labelRes: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    ActionTile(
        label = stringResource(labelRes),
        onClick = onClick,
        icon = icon,
        modifier = Modifier.padding(vertical = 2.dp)
    )
}
