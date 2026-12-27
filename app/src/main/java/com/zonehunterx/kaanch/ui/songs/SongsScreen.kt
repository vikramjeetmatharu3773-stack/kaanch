package com.zonehunterx.kaanch.ui.songs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.repo.SongSort
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.DeleteConfirmDialog
import com.zonehunterx.kaanch.ui.SelectionActionsBar
import com.zonehunterx.kaanch.ui.component.EmptyState
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import com.zonehunterx.kaanch.ui.component.SongCollection
import com.zonehunterx.kaanch.ui.component.SongGridCell
import com.zonehunterx.kaanch.ui.component.SortDialog
import com.zonehunterx.kaanch.ui.component.SongActionsSheet
import com.zonehunterx.kaanch.ui.onRowSwipe
import com.zonehunterx.kaanch.ui.onSongLongPress
import com.zonehunterx.kaanch.ui.onSongTap
import com.zonehunterx.kaanch.ui.scanNow

/** All songs with sort, list/compact/grid views, fast scroll and multi-select. */
@Composable
fun SongsScreen(
    vm: MusicViewModel,
    onOpenSearch: () -> Unit,
    onEditTags: (List<String>) -> Unit,
    onEditLyrics: (SongEntity) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenArtist: (String) -> Unit
) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val users by vm.userMap.collectAsStateWithLifecycle()
    val playCounts by vm.playCounts.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val selected by vm.selectedKeys.collectAsStateWithLifecycle()
    val listModes by vm.listModes.collectAsStateWithLifecycle()

    var sortField by rememberSaveable { mutableStateOf(SongSort.TITLE) }
    var descending by rememberSaveable { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }
    var menuSong by remember { mutableStateOf<SongEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<SongEntity?>(null) }
    val deleter = com.zonehunterx.kaanch.ui.rememberSongDeleter(vm)

    val mode = listModes["songs"] ?: "list"
    val gridColumns = settings.int("list.gridColumns").coerceIn(2, 5)
    val sorted = remember(songs, sortField, descending, playCounts, users) {
        SongSort.sort(songs, sortField, descending, playCounts, users)
    }
    val editKeys: (List<String>) -> Unit = remember { { keys -> vm.clearSelection(); onEditTags(keys) } }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.tab_songs),
            subtitle = stringResource(R.string.songs_count, sorted.size),
            actions = {
                IconButton(onClick = onOpenSearch) { Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.action_search)) }
                IconButton(onClick = { showSort = true }) { Icon(Icons.Rounded.Sort, contentDescription = stringResource(R.string.action_sort)) }
            }
        )
        SelectionActionsBar(vm = vm, songs = sorted, onEditTags = editKeys)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                FilterChip(selected = mode == "list", onClick = { vm.setListMode("songs", "list") }, label = { Text(stringResource(R.string.view_list)) })
                FilterChip(selected = mode == "compact", onClick = { vm.setListMode("songs", "compact") }, label = { Text(stringResource(R.string.view_compact)) })
                FilterChip(selected = mode == "grid", onClick = { vm.setListMode("songs", "grid") }, label = { Text(stringResource(R.string.view_grid)) })
            }
        }
        val empty: @Composable () -> Unit = {
            EmptyState(
                title = stringResource(R.string.empty_library),
                message = stringResource(R.string.empty_library_hint),
                actionLabel = stringResource(R.string.action_scan_now),
                onAction = { vm.scanNow() }
            )
        }
        Box(modifier = Modifier.fillMaxSize()) {
            if (mode == "grid") {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 120.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (sorted.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) { empty() }
                    }
                    items(sorted, key = { it.key }) { song ->
                        SongGridCell(
                            song = song,
                            isCurrent = song.key == player.currentKey,
                            selected = song.key in selected,
                            selectionMode = selected.isNotEmpty(),
                            onTap = { vm.onSongTap(song, sorted) },
                            onLongPress = { vm.onSongLongPress(song) }
                        )
                    }
                }
            } else {
                SongCollection(
                    songs = sorted,
                    playingKey = player.currentKey,
                    isPlaying = player.isPlaying,
                    users = users,
                    settings = settings,
                    selectedKeys = selected,
                    listMode = mode,
                    emptyContent = empty,
                    onTap = { vm.onSongTap(it, sorted) },
                    onLongPress = { vm.onSongLongPress(it) },
                    onMore = { menuSong = it },
                    onSwipe = { kind, song -> vm.onRowSwipe(kind, song) }
                )
            }
        }
    }

    if (showSort) {
        SortDialog(
            title = stringResource(R.string.sort_title),
            fields = sortFields(),
            selectedField = sortField,
            descending = descending,
            onPickField = { sortField = it },
            onToggleDirection = { descending = !descending },
            onDismiss = { showSort = false }
        )
    }
    val showMenu = menuSong
    if (showMenu != null) {
        SongActionsSheet(
            vm = vm,
            song = showMenu,
            queue = sorted,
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
fun sortFields(): List<Pair<String, String>> = listOf(
    SongSort.TITLE to stringResource(R.string.sort_title),
    SongSort.ARTIST to stringResource(R.string.sort_artist),
    SongSort.ALBUM to stringResource(R.string.sort_album),
    SongSort.DATE_ADDED to stringResource(R.string.sort_date_added),
    SongSort.DATE_MODIFIED to stringResource(R.string.sort_date_modified),
    SongSort.DURATION to stringResource(R.string.sort_duration),
    SongSort.SIZE to stringResource(R.string.sort_size),
    SongSort.PLAYS to stringResource(R.string.sort_plays)
)
