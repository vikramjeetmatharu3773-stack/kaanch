package com.zonehunterx.kaanch.ui.player

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Ringtone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.playback.PlayerUiState
import com.zonehunterx.kaanch.playback.SleepMode
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.PlaylistPickerDialog
import com.zonehunterx.kaanch.ui.component.Artwork
import com.zonehunterx.kaanch.ui.component.EmptyState
import com.zonehunterx.kaanch.ui.component.MusicSeekBar
import com.zonehunterx.kaanch.ui.component.formatTime
import com.zonehunterx.kaanch.ui.setRingtone
import com.zonehunterx.kaanch.ui.shareSongs

/** Full player with four styles, lyrics, queue, sleep timer, A-B repeat, bookmarks and extras. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    vm: MusicViewModel,
    onBack: () -> Unit,
    onOpenRoute: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val player by vm.player.collectAsStateWithLifecycle()
    val songMap by vm.songMap.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var panel by remember { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    val style = settings.str("player.style")
    val buttons = remember(settings.str("player.buttons")) { settings.list("player.buttons") }
    val song = player.currentKey?.let { songMap[it] }
    val showLyrics = style == "lyrics" || panel == "lyrics"
    val keepSetting = settings.str("motion.keepScreenOn")
    val keepOn = keepSetting == "player" || (keepSetting == "lyrics" && showLyrics)
    LaunchedEffect(keepOn) { view.keepScreenOn = keepOn }
    DisposableEffect(Unit) { onDispose { view.keepScreenOn = false } }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(R.string.action_back)) }
            Text(
                text = stringResource(R.string.now_playing),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.action_more)) }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (song != null) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.action_add_to_playlist)) }, onClick = { menuOpen = false; showPlaylistPicker = true })
                        DropdownMenuItem(text = { Text(stringResource(R.string.action_share)) }, onClick = { menuOpen = false; vm.shareSongs(context, listOf(song)) })
                        DropdownMenuItem(text = { Text(stringResource(R.string.action_set_ringtone)) }, onClick = { menuOpen = false; vm.setRingtone(song) })
                        DropdownMenuItem(text = { Text(stringResource(R.string.action_edit_tags)) }, onClick = { menuOpen = false; onOpenRoute("tag_editor/${Uri.encode(song.key)}") })
                        DropdownMenuItem(text = { Text(stringResource(R.string.action_edit_lyrics)) }, onClick = { menuOpen = false; onOpenRoute("lyrics_editor/${Uri.encode(song.key)}") })
                        if (song.album.isNotBlank()) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.action_go_to_album)) }, onClick = { menuOpen = false; onOpenRoute("group/album/${Uri.encode(song.album)}") })
                        }
                        if (song.artist.isNotBlank()) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.action_go_to_artist)) }, onClick = { menuOpen = false; onOpenRoute("group/artist/${Uri.encode(song.artist)}") })
                        }
                        DropdownMenuItem(text = { Text(stringResource(R.string.bookmarks_title)) }, onClick = { menuOpen = false; panel = "bookmarks" })
                        DropdownMenuItem(text = { Text(stringResource(R.string.ab_title)) }, onClick = { menuOpen = false; panel = "ab" })
                    }
                }
            }
        }

        if (song == null) {
            EmptyState(
                title = stringResource(R.string.now_playing_empty_title),
                message = stringResource(R.string.now_playing_empty_message),
                modifier = Modifier.weight(1f)
            )
            return@Column
        }

        if (showLyrics) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Artwork(song, modifier = Modifier.size(44.dp), shape = MaterialTheme.shapes.medium)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(song.title.ifBlank { song.fileName }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (style != "lyrics" && panel == "lyrics") {
                    IconButton(onClick = { panel = null }) { Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.lyrics_hide)) }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                LyricsPanel(vm = vm, song = song, modifier = Modifier.fillMaxWidth())
            }
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when (style) {
                    "vinyl" -> VinylStyle(song = song, isPlaying = player.isPlaying, modifier = Modifier.fillMaxWidth())
                    "minimal" -> MinimalStyle(
                        song = song,
                        positionMs = player.positionMs,
                        durationMs = player.durationMs,
                        onSeek = { vm.playerConnection.seekTo(it) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    else -> ArtworkStyle(song = song, modifier = Modifier.fillMaxWidth())
                }
            }
            if (style != "minimal") TitleBlock(vm = vm, song = song, player = player)
        }

        val duration = maxOf(player.durationMs, song.durationMs)
        if (showLyrics || style != "minimal") {
            val safeDuration = duration.coerceAtLeast(1L)
            MusicSeekBar(
                positionMs = player.positionMs,
                durationMs = safeDuration,
                onSeek = { vm.playerConnection.seekTo(it) },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Text(formatTime(player.positionMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Text("-${formatTime((safeDuration - player.positionMs).coerceAtLeast(0L))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            ShuffleButton(vm.playerConnection, player)
            IconButton(onClick = { vm.playerConnection.skipPrevious() }) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.action_previous), modifier = Modifier.size(38.dp))
            }
            FilledIconButton(
                onClick = { vm.playerConnection.playPause() },
                modifier = Modifier.size(68.dp)
            ) {
                Icon(
                    imageVector = if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(if (player.isPlaying) R.string.pause else R.string.play),
                    modifier = Modifier.size(38.dp)
                )
            }
            IconButton(onClick = { vm.playerConnection.skipNext() }) {
                Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.action_next), modifier = Modifier.size(38.dp))
            }
            RepeatButton(vm.playerConnection, player)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            if ("lyrics" in buttons) {
                FilterChip(
                    selected = panel == "lyrics" || style == "lyrics",
                    onClick = { panel = if (panel == "lyrics") null else "lyrics" },
                    label = { Text(stringResource(R.string.player_btn_lyrics)) },
                    leadingIcon = { Icon(Icons.Rounded.Lyrics, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
            if ("queue" in buttons) {
                FilterChip(selected = panel == "queue", onClick = { panel = "queue" }, label = { Text(stringResource(R.string.player_btn_queue)) }, leadingIcon = { Icon(Icons.Rounded.QueueMusic, contentDescription = null, modifier = Modifier.size(18.dp)) })
            }
            if ("timer" in buttons) {
                val timerActive = player.sleepMode != SleepMode.OFF
                FilterChip(selected = panel == "timer" || timerActive, onClick = { panel = "timer" }, label = { Text(stringResource(R.string.player_btn_timer)) }, leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp)) })
            }
            if ("eq" in buttons) {
                FilterChip(selected = false, onClick = { onOpenRoute("eq") }, label = { Text(stringResource(R.string.player_btn_eq)) }, leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp)) })
            }
        }
    }

    if (showPlaylistPicker && song != null) {
        PlaylistPickerDialog(vm, listOf(song.key), onDismiss = { showPlaylistPicker = false })
    }

    val openPanel = panel
    if (openPanel != null && openPanel != "lyrics" && song != null) {
        ModalBottomSheet(onDismissRequest = { panel = null }, containerColor = MaterialTheme.colorScheme.surface) {
            when (openPanel) {
                "queue" -> QueuePanel(vm = vm, onClose = { panel = null })
                "timer" -> TimerPanel(vm = vm)
                "ab" -> AbRepeatPanel(vm = vm, positionMs = player.positionMs, state = player.abRepeat)
                "bookmarks" -> BookmarksPanel(
                    vm = vm,
                    song = song,
                    positionMs = player.positionMs,
                    durationMs = durationOf(player, song),
                    onSeek = { panel = null }
                )
            }
        }
    }
}

private fun durationOf(player: PlayerUiState, song: SongEntity): Long = maxOf(player.durationMs, song.durationMs)

@Composable
private fun TitleBlock(vm: MusicViewModel, song: SongEntity, player: PlayerUiState) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = song.title.ifBlank { song.fileName },
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.artist.ifBlank { song.album },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (player.speed != 1f) {
                Text(
                    text = stringResource(R.string.speed_badge, player.speed),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        playbackErrorRes(player.errorMessage)?.let { res ->
            Text(
                text = stringResource(res),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (player.errorMessage != null) {
            TextButton(onClick = { vm.playerConnection.clearError() }) { Text(stringResource(R.string.action_dismiss)) }
        }
    }
}
