package com.zonehunterx.kaanch.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.PlaylistEntity
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ConfirmDialog
import com.zonehunterx.kaanch.ui.component.DeleteConfirmDialog
import com.zonehunterx.kaanch.ui.component.SongActionsSheet
import com.zonehunterx.kaanch.ui.component.TextInputDialog
import com.zonehunterx.kaanch.ui.deletePlaylist
import com.zonehunterx.kaanch.ui.rememberSongDeleter
import com.zonehunterx.kaanch.ui.removeFromPlaylist
import com.zonehunterx.kaanch.ui.renamePlaylist

/** Rename, delete, remove-from-playlist and per-song action sheet overlays for a playlist. */
@Composable
internal fun PlaylistDialogs(
    vm: MusicViewModel,
    playlistId: Long,
    current: PlaylistEntity,
    songs: List<SongEntity>,
    isSmart: Boolean,
    renameOpen: Boolean,
    onRenameOpenChange: (Boolean) -> Unit,
    deleteOpen: Boolean,
    onDeleteOpenChange: (Boolean) -> Unit,
    menuSong: SongEntity?,
    onMenuSongChange: (SongEntity?) -> Unit,
    onBack: () -> Unit,
    editKeys: (List<String>) -> Unit,
    onEditLyrics: (SongEntity) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit
) {
    val deleter = rememberSongDeleter(vm)
    var removeOpen by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<SongEntity?>(null) }

    if (renameOpen) {
        TextInputDialog(
            title = stringResource(R.string.action_rename),
            label = stringResource(R.string.playlist_name),
            initial = current.name,
            confirmLabel = stringResource(R.string.action_save),
            onConfirm = { name ->
                onRenameOpenChange(false)
                vm.renamePlaylist(playlistId, name)
            },
            onDismiss = { onRenameOpenChange(false) }
        )
    }
    if (deleteOpen) {
        ConfirmDialog(
            title = stringResource(R.string.delete_playlist_title),
            message = stringResource(R.string.delete_playlist_message, current.name),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                onDeleteOpenChange(false)
                vm.deletePlaylist(playlistId) { onBack() }
            },
            onDismiss = { onDeleteOpenChange(false) }
        )
    }
    if (removeOpen) {
        val target = menuSong
        ConfirmDialog(
            title = stringResource(R.string.action_remove_from_playlist),
            message = stringResource(R.string.remove_from_playlist_message),
            confirmLabel = stringResource(R.string.action_remove),
            onConfirm = {
                removeOpen = false
                if (target != null) vm.removeFromPlaylist(playlistId, target.key) else Unit
            },
            onDismiss = { removeOpen = false }
        )
    }
    val shown = menuSong
    if (shown != null && !removeOpen) {
        SongActionsSheet(
            vm = vm,
            song = shown,
            queue = songs,
            onDismiss = { onMenuSongChange(null) },
            onEditTags = { editKeys(listOf(shown.key)) },
            onEditLyrics = { onEditLyrics(shown) },
            onDelete = { pendingDelete = shown },
            onOpenAlbum = onOpenAlbum,
            onOpenArtist = onOpenArtist,
            extraLabelRes = if (!isSmart) R.string.action_remove_from_playlist else null,
            onExtra = if (!isSmart) ({ removeOpen = true }) else null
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
