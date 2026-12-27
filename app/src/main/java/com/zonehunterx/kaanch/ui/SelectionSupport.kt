package com.zonehunterx.kaanch.ui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.PlaylistEntity
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.db.TagEntity
import com.zonehunterx.kaanch.data.media.DeleteResult
import com.zonehunterx.kaanch.ui.component.ConfirmDialog
import com.zonehunterx.kaanch.ui.component.SelectionBar
import com.zonehunterx.kaanch.ui.component.TextInputDialog
import kotlinx.coroutines.launch

/**
 * Launches the system delete confirmation when MediaStore requires it and reports it back to the
 * view model. Never deletes anything without the system dialog on Android 11+.
 */
@Composable
fun rememberSongDeleter(vm: MusicViewModel): (List<SongEntity>) -> Unit {
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) vm.onFilesDeleted()
        else vm.notify(R.string.msg_delete_cancelled)
    }
    return remember(vm) {
        { songs ->
            if (songs.isNotEmpty()) {
                scope.launch {
                    when (val result = vm.deleteSongs(songs)) {
                        is DeleteResult.NeedsConfirmation -> runCatching {
                            launcher.launch(IntentSenderRequest.Builder(result.intentSender).build())
                        }.onFailure { vm.notify(R.string.msg_action_failed) }
                        is DeleteResult.Failed -> Unit
                        DeleteResult.Done -> vm.onFilesDeleted()
                    }
                }
            }
        }
    }
}

/** Asks before deleting, then hands over to the system confirmation flow. */
@Composable
fun DeleteConfirmDialog(count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.delete_title),
        message = stringResource(R.string.delete_message, count),
        confirmLabel = stringResource(R.string.action_delete),
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

/** Picks an existing playlist or creates a new one for the given song keys. */
@Composable
fun PlaylistPickerDialog(vm: MusicViewModel, keys: List<String>, onDismiss: () -> Unit, onCreated: (Long) -> Unit = {}) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    if (creating) {
        TextInputDialog(
            title = stringResource(R.string.new_playlist),
            label = stringResource(R.string.playlist_name),
            confirmLabel = stringResource(R.string.action_create),
            onConfirm = { name -> vm.createPlaylist(name, keys) { id -> onCreated(id) } },
            onDismiss = onDismiss
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_add_to_playlist)) },
        text = {
            Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { creating = true }.padding(vertical = 12.dp)
                ) {
                    Text(stringResource(R.string.new_playlist), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                }
                playlists.forEach { playlist ->
                    Column(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.addToPlaylist(playlist.id, keys)
                            if (keys.isNotEmpty()) vm.clearSelection()
                            onDismiss()
                        }.padding(vertical = 10.dp)
                    ) {
                        Text(playlist.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (playlist.smartRulesJson != null) {
                            Text(stringResource(R.string.label_smart_playlist), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (playlists.isEmpty()) {
                    Text(stringResource(R.string.playlists_empty), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

/** Adds the given song keys to an existing tag or creates a new tag. */
@Composable
fun TagPickerDialog(vm: MusicViewModel, keys: List<String>, onDismiss: () -> Unit) {
    val tags by vm.tags.collectAsStateWithLifecycle()
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_tag)) },
        text = {
            Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                TextInputDialogInline(
                    value = newName,
                    onValueChange = { newName = it },
                    label = stringResource(R.string.tag_name),
                    confirmLabel = stringResource(R.string.action_create),
                    onConfirm = {
                        if (newName.isNotBlank()) {
                            vm.createTag(newName, keys)
                            vm.clearSelection()
                            onDismiss()
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                tags.forEach { tag: TagEntity ->
                    Text(
                        text = "#${tag.name}",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.addKeysToTag(tag.id, keys)
                            vm.clearSelection()
                            onDismiss()
                        }.padding(vertical = 10.dp)
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
private fun TextInputDialogInline(value: String, onValueChange: (String) -> Unit, label: String, confirmLabel: String, onConfirm: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        androidx.compose.material3.OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        TextButton(onClick = onConfirm) { Text(confirmLabel) }
    }
}

/**
 * The multi-select bar plus its playlist/tag/delete dialogs. Shown at the top of any song list
 * while songs are selected. [onEditTags] receives the selected keys.
 */
@Composable
fun SelectionActionsBar(
    vm: MusicViewModel,
    songs: List<SongEntity>,
    onEditTags: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected by vm.selectedKeys.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val del = rememberSongDeleter(vm)
    var showPlaylist by remember { mutableStateOf(false) }
    var showTag by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    val chosen = remember(selected, songs) { songs.filter { it.key in selected } }
    val keys = remember(selected) { selected.toList() }
    if (selected.isEmpty()) return
    SelectionBar(
        count = selected.size,
        onClose = { vm.clearSelection() },
        onPlay = {
            if (chosen.isNotEmpty()) {
                vm.playSong(chosen.first(), chosen)
                vm.clearSelection()
            }
        },
        onQueue = {
            vm.addToQueueSongs(chosen)
            vm.clearSelection()
        },
        onPlaylist = { showPlaylist = true },
        onFavorite = {
            vm.addKeysToFavorites(keys)
            vm.clearSelection()
        },
        onTag = { showTag = true },
        onEdit = { onEditTags(keys) },
        onShare = { vm.shareSongs(context, chosen) },
        onDelete = { showDelete = true },
        modifier = modifier
    )
    if (showPlaylist) PlaylistPickerDialog(vm, keys, onDismiss = { showPlaylist = false })
    if (showTag) TagPickerDialog(vm, keys, onDismiss = { showTag = false })
    if (showDelete) {
        DeleteConfirmDialog(
            count = chosen.size,
            onConfirm = {
                showDelete = false
                val toDelete = chosen
                vm.clearSelection()
                del(toDelete)
            },
            onDismiss = { showDelete = false }
        )
    }
}

/** Encodes selected keys for the tag editor route. */
fun encodeKeys(keys: List<String>): String = keys.joinToString(",") { android.net.Uri.encode(it) }

fun decodeKeys(raw: String): List<String> =
    raw.split(',').mapNotNull { runCatching { android.net.Uri.decode(it) }.getOrNull() }.filter { it.isNotBlank() }

@Suppress("unused")
private fun unusedPlaylist(p: PlaylistEntity) = p
