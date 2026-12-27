package com.zonehunterx.kaanch.ui.library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.media.ScanFilters
import com.zonehunterx.kaanch.data.repo.SmartPlaylistEngine
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.SelectionActionsBar
import com.zonehunterx.kaanch.ui.component.CoverOrArtwork
import com.zonehunterx.kaanch.ui.component.EmptyState
import com.zonehunterx.kaanch.ui.component.ReorderableColumn
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import com.zonehunterx.kaanch.ui.component.SongCollection
import com.zonehunterx.kaanch.ui.component.onRowSwipe
import com.zonehunterx.kaanch.ui.component.onSongLongPress
import com.zonehunterx.kaanch.ui.component.onSongTap
import com.zonehunterx.kaanch.ui.duplicatePlaylist
import com.zonehunterx.kaanch.ui.exportM3u
import com.zonehunterx.kaanch.ui.playShuffled
import com.zonehunterx.kaanch.ui.playSong
import com.zonehunterx.kaanch.ui.reorderPlaylist
import com.zonehunterx.kaanch.ui.setPlaylistCover

/** Manual or smart playlist: play, reorder, rename, duplicate, cover, export M3U, delete. */
@Composable
fun PlaylistScreen(
    vm: MusicViewModel,
    playlistId: Long,
    onBack: () -> Unit,
    onOpenSmartEditor: (Long) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onEditTags: (List<String>) -> Unit,
    onEditLyrics: (SongEntity) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit
) {
    val context = LocalContext.current
    val playlistFlow = remember(playlistId) { vm.playlistsRepo.observePlaylist(playlistId) }
    val manualFlow = remember(playlistId) { vm.playlistsRepo.observePlaylistSongs(playlistId) }
    val smartFlow = remember(playlistId) { vm.playlistsRepo.observeSmartSongs(playlistId) }
    val playlist by playlistFlow.collectAsStateWithLifecycle(initialValue = null)
    val manual by manualFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val smart by smartFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by vm.settings.collectAsStateWithLifecycle()
    val users by vm.userMap.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val selected by vm.selectedKeys.collectAsStateWithLifecycle()

    val isSmart = playlist?.smartRulesJson != null
    val songs = if (isSmart) smart else manual
    var menuOpen by remember { mutableStateOf(false) }
    var renameOpen by remember { mutableStateOf(false) }
    var deleteOpen by remember { mutableStateOf(false) }
    var reorderMode by remember { mutableStateOf(false) }
    var reorderList by remember(isSmart) { mutableStateOf<List<String>>(emptyList()) }
    var menuSong by remember { mutableStateOf<SongEntity?>(null) }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            vm.setPlaylistCover(playlistId, uri.toString())
        }
    }

    if (playlist == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(title = stringResource(R.string.label_playlist), onBack = onBack)
            EmptyState(title = stringResource(R.string.playlist_missing_title), message = stringResource(R.string.playlist_missing_message))
        }
        return
    }
    val current = playlist
    val songByKey = remember(songs) { songs.associateBy { it.key } }
    val editKeys: (List<String>) -> Unit = remember { { keys -> vm.clearSelection(); onEditTags(keys) } }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = current.name,
            subtitle = stringResource(if (isSmart) R.string.label_smart_playlist else R.string.label_playlist) + " · " + stringResource(R.string.count_songs, songs.size),
            onBack = onBack,
            actions = {
                if (isSmart) {
                    IconButton(onClick = { onOpenSmartEditor(playlistId) }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.action_edit_rules))
                    }
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.action_more))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (isSmart) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.action_edit_rules)) }, onClick = { menuOpen = false; onOpenSmartEditor(playlistId) })
                        } else {
                            DropdownMenuItem(text = { Text(stringResource(R.string.action_reorder)) }, onClick = {
                                menuOpen = false
                                reorderList = songs.map { it.key }
                                reorderMode = !reorderMode
                            })
                        }
                        DropdownMenuItem(text = { Text(stringResource(R.string.action_rename)) }, onClick = { menuOpen = false; renameOpen = true })
                        DropdownMenuItem(text = { Text(stringResource(R.string.action_duplicate)) }, onClick = {
                            menuOpen = false
                            vm.duplicatePlaylist(playlistId) { newId -> onOpenPlaylist(newId) }
                        })
                        DropdownMenuItem(text = { Text(stringResource(R.string.action_change_cover)) }, onClick = {
                            menuOpen = false
                            coverPicker.launch(arrayOf("image/*"))
                        })
                        if (!current.coverUri.isNullOrBlank()) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.action_remove_cover)) }, onClick = {
                                menuOpen = false
                                vm.setPlaylistCover(playlistId, null)
                            })
                        }
                        DropdownMenuItem(text = { Text(stringResource(R.string.action_export_m3u)) }, onClick = {
                            menuOpen = false
                            vm.exportM3u(playlistId, current.name)
                        })
                        DropdownMenuItem(text = { Text(stringResource(R.string.action_delete)) }, onClick = { menuOpen = false; deleteOpen = true })
                    }
                }
            }
        )
        SelectionActionsBar(vm = vm, songs = songs, onEditTags = editKeys)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            CoverOrArtwork(
                coverUri = current.coverUri,
                song = SongGroups.artSong(songs),
                modifier = Modifier.size(84.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (isSmart) stringResource(R.string.smart_summary) else stringResource(R.string.count_songs, songs.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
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
        if (reorderMode && !isSmart) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    stringResource(R.string.reorder_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(onClick = {
                    reorderMode = false
                    vm.reorderPlaylist(playlistId, reorderList)
                }) { Text(stringResource(R.string.action_done)) }
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                ReorderableColumn(
                    items = reorderList,
                    key = { it },
                    onMove = { from, to ->
                        if (from in reorderList.indices && to in reorderList.indices) {
                            reorderList = reorderList.toMutableList().apply { add(to, removeAt(from)) }
                        }
                    }
                ) { key, index, handle, _ ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text("${index + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(28.dp))
                        val s = songByKey[key]
                        if (s != null) {
                            com.zonehunterx.kaanch.ui.component.Artwork(s, modifier = Modifier.size(42.dp), shape = MaterialTheme.shapes.small)
                        }
                        Text(
                            text = s?.title ?: songByKey[reorderList.getOrNull(index) ?: key]?.fileName ?: key,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
                        )
                        Icon(Icons.Rounded.DragHandle, contentDescription = stringResource(R.string.action_reorder), modifier = handle.padding(8.dp))
                    }
                }
            }
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                SongCollection(
                    songs = songs,
                    playingKey = player.currentKey,
                    isPlaying = player.isPlaying,
                    users = users,
                    settings = settings,
                    selectedKeys = selected,
                    listMode = "list",
                    emptyContent = {
                        EmptyState(
                            title = stringResource(R.string.empty_playlist_title),
                            message = stringResource(R.string.empty_playlist_message),
                            actionLabel = if (isSmart) stringResource(R.string.action_edit_rules) else null,
                            onAction = if (isSmart) ({ onOpenSmartEditor(playlistId) }) else null
                        )
                    },
                    onTap = { vm.onSongTap(it, songs) },
                    onLongPress = { vm.onSongLongPress(it) },
                    onMore = { menuSong = it },
                    onSwipe = { kind, song -> vm.onRowSwipe(kind, song) }
                )
            }
        }
    }

    PlaylistDialogs(
        vm = vm,
        playlistId = playlistId,
        current = current,
        songs = songs,
        isSmart = isSmart,
        renameOpen = renameOpen,
        onRenameOpenChange = { renameOpen = it },
        deleteOpen = deleteOpen,
        onDeleteOpenChange = { deleteOpen = it },
        menuSong = menuSong,
        onMenuSongChange = { menuSong = it },
        onBack = onBack,
        editKeys = editKeys,
        onEditLyrics = onEditLyrics,
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist
    )
}
