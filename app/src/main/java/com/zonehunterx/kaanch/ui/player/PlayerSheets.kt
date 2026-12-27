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
import com.zonehunterx.kaanch.ui.setLyricsOffset
import kotlinx.coroutines.launch

/** Sleep timer: minutes (5-90), end of song, end of queue, fade length, turn off. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerPanel(vm: MusicViewModel) {
    val player by vm.player.collectAsStateWithLifecycle()
    var minutes by remember { mutableLongStateOf(30L) }
    var fadeMs by remember { mutableLongStateOf(5000L) }
    val presets = listOf(5, 10, 15, 30, 45, 60, 90)
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 22.dp)) {
        Text(stringResource(R.string.timer_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        val active = player.sleepMode
        if (active != SleepMode.OFF) {
            val label = when (active) {
                SleepMode.MINUTES -> stringResource(R.string.timer_active_minutes, formatTime(player.sleepRemainingMs))
                SleepMode.END_OF_SONG -> stringResource(R.string.timer_active_song)
                SleepMode.END_OF_QUEUE -> stringResource(R.string.timer_active_queue)
                SleepMode.OFF -> ""
            }
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        } else {
            Text(stringResource(R.string.timer_off), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.timer_minutes), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { value ->
                FilterChip(selected = minutes == value.toLong(), onClick = { minutes = value.toLong() }, label = { Text(stringResource(R.string.timer_minutes_value, value)) })
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.timer_fade), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(110.dp))
            Slider(
                value = fadeMs.toFloat(),
                onValueChange = { fadeMs = it.toLong() },
                valueRange = 0f..15000f,
                steps = 14,
                modifier = Modifier.weight(1f)
            )
            Text(stringResource(R.string.timer_seconds, fadeMs / 1000L), style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(48.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { vm.playerConnection.startSleepTimer(minutes.toInt(), fadeMs) }) { Text(stringResource(R.string.timer_start)) }
            OutlinedButton(onClick = { vm.playerConnection.setSleepEndOfSong() }) { Text(stringResource(R.string.timer_end_song)) }
            OutlinedButton(onClick = { vm.playerConnection.setSleepEndOfQueue() }) { Text(stringResource(R.string.timer_end_queue)) }
        }
        if (active != SleepMode.OFF) {
            TextButton(onClick = { vm.playerConnection.cancelSleepTimer() }) { Text(stringResource(R.string.timer_turn_off)) }
        }
    }
}

/** A-B repeat: set A, set B, turn the loop on or off, clear. */
@Composable
fun AbRepeatPanel(vm: MusicViewModel, positionMs: Long, state: AbRepeatState) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 22.dp)) {
        Text(stringResource(R.string.ab_title), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.ab_position, formatTime(positionMs)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(
                R.string.ab_range,
                state.aMs?.let { formatTime(it) } ?: "—",
                state.bMs?.let { formatTime(it) } ?: "—"
            ),
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            stringResource(if (state.enabled) R.string.ab_on else R.string.ab_off),
            style = MaterialTheme.typography.labelMedium,
            color = if (state.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val next = AbRepeatLogic.setA(state, positionMs)
                vm.playerConnection.setAbRepeat(next.aMs, next.bMs, false)
            }) { Text(stringResource(R.string.ab_set_a)) }
            Button(onClick = {
                val withB = AbRepeatLogic.setB(state, positionMs)
                vm.playerConnection.setAbRepeat(withB.aMs, withB.bMs, withB.isComplete)
            }) { Text(stringResource(R.string.ab_set_b)) }
            OutlinedButton(onClick = { vm.playerConnection.setAbRepeat(state.aMs, state.bMs, !state.enabled) }, enabled = state.isComplete) {
                Text(stringResource(if (state.enabled) R.string.ab_turn_off else R.string.ab_turn_on))
            }
            TextButton(onClick = { vm.playerConnection.setAbRepeat(null, null, false) }) { Text(stringResource(R.string.action_clear)) }
        }
    }
}

/** Position bookmarks for the current song. */
@Composable
fun BookmarksPanel(vm: MusicViewModel, song: SongEntity, positionMs: Long, durationMs: Long, onSeek: () -> Unit) {
    val scope = rememberCoroutineScope()
    val flow = remember(song.key) { vm.library.playlistDao.observeBookmarks(song.key) }
    val bookmarks by flow.collectAsStateWithLifecycle(initialValue = emptyList())
    val dao = vm.library.playlistDao
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.bookmarks_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Button(onClick = {
                if (Bookmarks.isValid(positionMs, durationMs)) {
                    val item = Bookmarks.create(song.key, positionMs, "")
                    scope.launch { runCatching { dao.insertBookmark(item) } }
                }
            }) {
                Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.bookmark_add_at, formatTime(positionMs)))
            }
        }
        Spacer(Modifier.height(8.dp))
        val sorted: List<BookmarkEntity> = remember(bookmarks) { Bookmarks.sorted(bookmarks) }
        if (sorted.isEmpty()) {
            Text(stringResource(R.string.bookmarks_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
                sorted.forEach { bookmark ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.playerConnection.seekTo(bookmark.positionMs)
                            onSeek()
                        }.padding(vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(bookmark.label.ifBlank { Bookmarks.format(bookmark.positionMs) }, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(Bookmarks.format(bookmark.positionMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { scope.launch { runCatching { dao.deleteBookmark(bookmark) } } }) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.action_delete))
                        }
                    }
                }
            }
        }
    }
}
