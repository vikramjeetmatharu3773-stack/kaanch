package com.zonehunterx.kaanch.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.SelectionActionsBar
import com.zonehunterx.kaanch.ui.component.Artwork
import com.zonehunterx.kaanch.ui.component.DeleteConfirmDialog
import com.zonehunterx.kaanch.ui.component.EmptyState
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import com.zonehunterx.kaanch.ui.component.SongActionsSheet
import com.zonehunterx.kaanch.ui.component.SongCollection
import com.zonehunterx.kaanch.ui.component.onRowSwipe
import com.zonehunterx.kaanch.ui.component.onSongLongPress
import com.zonehunterx.kaanch.ui.component.onSongTap
import com.zonehunterx.kaanch.ui.playShuffled
import com.zonehunterx.kaanch.ui.playSong
import com.zonehunterx.kaanch.ui.rememberSongDeleter
import com.zonehunterx.kaanch.ui.songs.sortFields

/**
 * Shared song list page: header (optional artwork/play/shuffle), selection bar, swipeable list
 * with fast scroller and the per-song overflow sheet.
 */
@Composable
fun SongListPane(
    vm: MusicViewModel,
    title: String,
    songs: List<SongEntity>,
    onEditTags: (List<String>) -> Unit,
    onEditLyrics: (SongEntity) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    headerArt: SongEntity? = null,
    onBack: (() -> Unit)? = null,
    emptyTitle: String? = null,
    emptyMessage: String? = null,
    extraHeader: (@Composable () -> Unit)? = null,
    listModeOverride: String? = null,
    onMoreCustom: ((SongEntity) -> Unit)? = null,
    headerActions: @Composable () -> Unit = {}
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val users by vm.userMap.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val selected by vm.selectedKeys.collectAsStateWithLifecycle()
    var menuSong by remember { mutableStateOf<SongEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<SongEntity?>(null) }
    val deleter = rememberSongDeleter(vm)
    val unknown = stringResource(R.string.unknown)

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = title, subtitle = subtitle, onBack = onBack, actions = headerActions)
        SelectionActionsBar(vm = vm, songs = songs, onEditTags = onEditTags)
        if (headerArt != null || songs.size > 1) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                if (headerArt != null) {
                    Artwork(song = headerArt, modifier = Modifier.size(84.dp), shape = MaterialTheme.shapes.large)
                    Spacer(Modifier.width(14.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (headerArt != null) (headerArt.album.ifBlank { headerArt.title.ifBlank { unknown } }) else stringResource(R.string.count_songs, songs.size),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (headerArt != null) {
                        Text(
                            text = stringResource(R.string.count_songs, songs.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { songs.firstOrNull()?.let { vm.playSong(it, songs) } }, enabled = songs.isNotEmpty()) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_play_all))
                    }
                    OutlinedButton(onClick = { vm.playShuffled(songs) }, enabled = songs.isNotEmpty()) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        if (extraHeader != null) extraHeader()
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val mode = listModeOverride ?: "list"
            SongCollection(
                songs = songs,
                playingKey = player.currentKey,
                isPlaying = player.isPlaying,
                users = users,
                settings = settings,
                selectedKeys = selected,
                listMode = if (mode == "compact") "compact" else "list",
                emptyContent = if (songs.isEmpty()) {
                    {
                        EmptyState(
                            title = emptyTitle ?: stringResource(R.string.empty_list_title),
                            message = emptyMessage ?: stringResource(R.string.empty_list_message)
                        )
                    }
                } else null,
                onTap = { vm.onSongTap(it, songs) },
                onLongPress = { vm.onSongLongPress(it) },
                onMore = { song -> if (onMoreCustom != null) onMoreCustom(song) else menuSong = song },
                onSwipe = { kind, song -> vm.onRowSwipe(kind, song) }
            )
        }
    }

    val showMenu = menuSong
    if (showMenu != null) {
        SongActionsSheet(
            vm = vm,
            song = showMenu,
            queue = songs,
            onDismiss = { menuSong = null },
            onEditTags = { onEditTags(listOf(showMenu.key)) },
            onEditLyrics = { onEditLyrics(showMenu) },
            onDelete = { pendingDelete = showMenu },
            onOpenAlbum = onOpenAlbum,
            onOpenArtist = onOpenArtist
        )
    }
    val toDelete = pendingDelete
    if (toDelete != null) {
        DeleteConfirmDialog(
            count = 1,
            onConfirm = {
                pendingDelete = null
                deleter(listOf(toDelete))
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
fun unusedSortFieldsRef() = sortFields()
