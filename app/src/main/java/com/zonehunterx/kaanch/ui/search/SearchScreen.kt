package com.zonehunterx.kaanch.ui.search

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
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
import com.zonehunterx.kaanch.ui.component.EmptyState
import com.zonehunterx.kaanch.ui.component.SongCollection
import com.zonehunterx.kaanch.ui.component.SongActionsSheet
import com.zonehunterx.kaanch.ui.component.DeleteConfirmDialog
import com.zonehunterx.kaanch.ui.component.onRowSwipe
import com.zonehunterx.kaanch.ui.component.onSongLongPress
import com.zonehunterx.kaanch.ui.component.onSongTap
import com.zonehunterx.kaanch.ui.rememberSongDeleter
import kotlinx.coroutines.delay

/** Instant search over title, artist, album, file name, lyrics and playlist names. */
@Composable
fun SearchScreen(
    vm: MusicViewModel,
    onBack: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onEditTags: (List<String>) -> Unit,
    onEditLyrics: (SongEntity) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit
) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val users by vm.userMap.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val selected by vm.selectedKeys.collectAsStateWithLifecycle()
    val lyricsIndex by vm.searchRepo.lyricsIndex.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("all") }
    var menuSong by remember { mutableStateOf<SongEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<SongEntity?>(null) }
    val deleter = rememberSongDeleter(vm)

    LaunchedEffect(Unit) { vm.searchRepo.warmLyricsIndex() }
    val debounced by produceState(initialValue = "", query) {
        delay(140L)
        value = query
    }
    val results = remember(debounced, songs, playlists, lyricsIndex) {
        vm.searchRepo.search(debounced, songs, playlists)
    }
    val editKeys: (List<String>) -> Unit = remember { { keys -> vm.clearSelection(); onEditTags(keys) } }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear)) }
                }
            },
            placeholder = { Text(stringResource(R.string.search_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
        ) {
            FilterChip(selected = filter == "all", onClick = { filter = "all" }, label = { Text(stringResource(R.string.search_filter_all)) })
            FilterChip(selected = filter == "songs", onClick = { filter = "songs" }, label = { Text(stringResource(R.string.search_filter_songs)) })
            FilterChip(selected = filter == "playlists", onClick = { filter = "playlists" }, label = { Text(stringResource(R.string.search_filter_playlists)) })
            Spacer(Modifier.weight(1f))
            if (debounced.isNotBlank()) {
                Text(
                    stringResource(R.string.search_result_count, results.songs.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        SelectionActionsBar(vm = vm, songs = results.songs, onEditTags = editKeys)
        if (debounced.isBlank()) {
            EmptyState(
                title = stringResource(R.string.search_empty_title),
                message = stringResource(R.string.search_empty_message),
                modifier = Modifier.weight(1f)
            )
        } else {
            val showPlaylists = filter != "songs" && results.playlists.isNotEmpty()
            if (showPlaylists) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    results.playlists.take(8).forEach { playlist ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { onOpenPlaylist(playlist.id) }.padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            Icon(
                                if (playlist.smartRulesJson != null) Icons.Rounded.SmartToy else Icons.Rounded.PlaylistPlay,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(playlist.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    stringResource(if (playlist.smartRulesJson != null) R.string.label_smart_playlist else R.string.label_playlist),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            if (filter != "playlists") {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    SongCollection(
                        songs = results.songs,
                        playingKey = player.currentKey,
                        isPlaying = player.isPlaying,
                        users = users,
                        settings = settings,
                        selectedKeys = selected,
                        listMode = "list",
                        emptyContent = {
                            EmptyState(
                                title = stringResource(R.string.search_no_results_title),
                                message = stringResource(R.string.search_no_results_message)
                            )
                        },
                        onTap = { vm.onSongTap(it, results.songs) },
                        onLongPress = { vm.onSongLongPress(it) },
                        onMore = { menuSong = it },
                        onSwipe = { kind, song -> vm.onRowSwipe(kind, song) }
                    )
                }
            } else if (results.playlists.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.search_no_results_title),
                    message = stringResource(R.string.search_no_results_message),
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
        }
    }
    val shown = menuSong
    if (shown != null) {
        SongActionsSheet(
            vm = vm,
            song = shown,
            queue = results.songs,
            onDismiss = { menuSong = null },
            onEditTags = { editKeys(listOf(shown.key)) },
            onEditLyrics = { onEditLyrics(shown) },
            onDelete = { pendingDelete = shown },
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
