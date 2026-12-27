package com.zonehunterx.kaanch.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.BookmarkEntity
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.repo.LyricsResult
import com.zonehunterx.kaanch.playback.AbRepeatLogic
import com.zonehunterx.kaanch.playback.AbRepeatState
import com.zonehunterx.kaanch.playback.Bookmarks
import com.zonehunterx.kaanch.playback.SleepMode
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.Artwork
import com.zonehunterx.kaanch.ui.component.ConfirmDialog
import com.zonehunterx.kaanch.ui.component.ReorderableColumn
import com.zonehunterx.kaanch.ui.component.TextInputDialog
import com.zonehunterx.kaanch.ui.component.formatTime
import com.zonehunterx.kaanch.ui.saveQueueAsPlaylist
import com.zonehunterx.kaanch.ui.setLyricsOffset
import com.zonehunterx.kaanch.playback.clearQueue
import com.zonehunterx.kaanch.playback.moveQueueItem
import com.zonehunterx.kaanch.playback.removeQueueItem
import com.zonehunterx.kaanch.playback.restoreQueueItem
import kotlinx.coroutines.launch

/** Queue sheet: reorder by drag handle, remove with Undo, jump to a song, save as playlist, clear. */
@Composable
fun QueuePanel(vm: MusicViewModel, onClose: () -> Unit) {
    val player by vm.player.collectAsStateWithLifecycle()
    val songMap by vm.songMap.collectAsStateWithLifecycle()
    var removed by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var showSave by remember { mutableStateOf(false) }
    var showClear by remember { mutableStateOf(false) }
    val keys = player.queueKeys

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.queue_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { showSave = true }, enabled = keys.isNotEmpty()) { Text(stringResource(R.string.queue_save_playlist)) }
            TextButton(onClick = { showClear = true }, enabled = keys.isNotEmpty()) { Text(stringResource(R.string.queue_clear)) }
        }
        val last = removed
        if (last != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Text(
                    stringResource(R.string.queue_removed, songMap[last.second]?.title ?: last.second),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    vm.playerConnection.restoreQueueItem(last.first, last.second)
                    removed = null
                }) { Text(stringResource(R.string.action_undo)) }
            }
        }
        if (keys.isEmpty()) {
            Text(
                stringResource(R.string.queue_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        } else {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                ReorderableColumn(
                    items = keys,
                    key = { it },
                    onMove = { from, to -> vm.playerConnection.moveQueueItem(from, to) }
                ) { key, index, handle, dragging ->
                    val song = songMap[key]
                    val isCurrent = key == player.currentKey
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable {
                                vm.playerConnection.jumpToQueueKey(key)
                                onClose()
                            }
                    ) {
                        Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(24.dp))
                        Artwork(song, modifier = Modifier.size(40.dp), shape = MaterialTheme.shapes.small)
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(
                                text = song?.title ?: key,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song?.artist.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (song != null) {
                            Text(formatTime(song.durationMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            removed = index to key
                            vm.playerConnection.removeQueueItem(index)
                        }) { Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_remove)) }
                        Icon(Icons.Rounded.DragHandle, contentDescription = stringResource(R.string.action_reorder), modifier = handle.padding(start = 6.dp, end = 2.dp))
                    }
                }
            }
        }
    }
    if (showSave) {
        TextInputDialog(
            title = stringResource(R.string.queue_save_playlist),
            label = stringResource(R.string.playlist_name),
            initial = vm.playlistsRepo.suggestPlaylistName(LocalContext.current.getString(R.string.playlist_queue_default)),
            confirmLabel = stringResource(R.string.action_save),
            onConfirm = { name -> vm.saveQueueAsPlaylist(name) },
            onDismiss = { showSave = false }
        )
    }
    if (showClear) {
        ConfirmDialog(
            title = stringResource(R.string.queue_clear),
            message = stringResource(R.string.queue_clear_message),
            confirmLabel = stringResource(R.string.action_clear),
            onConfirm = {
                vm.playerConnection.clearQueue()
                showClear = false
                onClose()
            },
            onDismiss = { showClear = false }
        )
    }
}
