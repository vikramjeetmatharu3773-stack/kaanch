package com.zonehunterx.kaanch.ui.library

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ConfirmDialog
import com.zonehunterx.kaanch.ui.deleteTag

/** All songs carrying one mood tag; the tag can be deleted from here. */
@Composable
fun TagSongsScreen(
    vm: MusicViewModel,
    tagId: Long,
    onBack: () -> Unit,
    onEditTags: (List<String>) -> Unit,
    onEditLyrics: (SongEntity) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit
) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val tags by vm.tags.collectAsStateWithLifecycle()
    val tagIdsBySong by vm.tagIdsBySong.collectAsStateWithLifecycle()
    val tag = remember(tags, tagId) { tags.firstOrNull { it.id == tagId } }
    val tagged = remember(songs, tagIdsBySong, tagId) {
        songs.filter { song -> tagId in (tagIdsBySong[song.key] ?: emptySet()) }
    }
    var confirmDelete by remember { mutableStateOf(false) }

    SongListPane(
        vm = vm,
        title = tag?.name?.let { "#$it" } ?: stringResource(R.string.action_tag),
        songs = tagged,
        onEditTags = onEditTags,
        onEditLyrics = onEditLyrics,
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
        onBack = onBack,
        subtitle = stringResource(R.string.count_songs, tagged.size),
        emptyTitle = stringResource(R.string.empty_tag_title),
        emptyMessage = stringResource(R.string.empty_tag_message),
        headerActions = {
            if (tag != null) {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.action_delete_tag))
                }
            }
        }
    )

    if (confirmDelete && tag != null) {
        ConfirmDialog(
            title = stringResource(R.string.action_delete_tag),
            message = stringResource(R.string.delete_tag_message, tag.name),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                vm.deleteTag(tagId)
                onBack()
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
