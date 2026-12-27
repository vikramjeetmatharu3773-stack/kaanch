package com.zonehunterx.kaanch.ui.folders

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.media.ScanFilters
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.addFolder
import com.zonehunterx.kaanch.ui.component.EmptyState
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import com.zonehunterx.kaanch.ui.component.SongRow
import com.zonehunterx.kaanch.ui.component.CompactSongRow
import com.zonehunterx.kaanch.ui.onSongLongPress
import com.zonehunterx.kaanch.ui.onSongTap
import com.zonehunterx.kaanch.ui.playShuffled
import com.zonehunterx.kaanch.ui.playSong
import com.zonehunterx.kaanch.ui.removeRule
import com.zonehunterx.kaanch.ui.setScanMode

/** Folder browser (from tags) plus SAF scan sources, include/exclude rules and scan mode. */
@Composable
fun FoldersScreen(vm: MusicViewModel) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val selected by vm.selectedKeys.collectAsStateWithLifecycle()
    var path by rememberSaveable { mutableStateOf("") }
    var includeSubfolders by rememberSaveable { mutableStateOf(false) }
    var pendingInclude by remember { mutableStateOf(true) }
    val scanMode = settings.str("scan.mode")

    val treePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) vm.addFolder(uri.toString(), include = pendingInclude)
    }

    val allFolders = remember(songs) {
        songs.map { ScanFilters.normalizeFolder(it.folder) }.filter { it.isNotEmpty() }.distinct().sorted()
    }
    val depth = if (path.isEmpty()) 0 else path.count { it == '/' }
    val subfolders = remember(allFolders, path) {
        allFolders.mapNotNull { folder ->
            if (!folder.startsWith(path)) return@mapNotNull null
            val rest = folder.removePrefix(path)
            if (rest.isEmpty()) return@mapNotNull null
            val segment = rest.substringBefore('/')
            if (segment.isEmpty()) null else segment
        }.distinct().sortedBy { it.lowercase() }
    }
    val folderSongs = remember(songs, path, includeSubfolders) {
        songs.filter { song ->
            val f = ScanFilters.normalizeFolder(song.folder)
            if (includeSubfolders) f.startsWith(path) else f == path
        }.sortedWith(compareBy({ it.disc }, { it.track }, { it.title.lowercase() }))
    }
    val crumbs: List<Pair<String, String>> = remember(path) {
        if (path.isEmpty()) emptyList() else {
            val parts = path.trimEnd('/').split('/')
            var acc = ""
            parts.map { seg -> acc += "$seg/"; acc to seg }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.tab_folders),
            subtitle = stringResource(R.string.count_songs, folderSongs.size)
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 130.dp)
        ) {
            item(key = "crumbs") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    Text(
                        text = stringResource(R.string.folders_all),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { path = "" }.padding(vertical = 6.dp, horizontal = 4.dp)
                    )
                    crumbs.forEach { (full, name) ->
                        Text(" / ", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (full == path) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { path = full }.padding(vertical = 6.dp, horizontal = 4.dp)
                        )
                    }
                }
            }
            item(key = "actions") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Button(
                        onClick = { folderSongs.firstOrNull()?.let { vm.playSong(it, folderSongs) } },
                        enabled = folderSongs.isNotEmpty()
                    ) { Text(stringResource(R.string.action_play)) }
                    OutlinedButton(
                        onClick = { vm.playShuffled(folderSongs) },
                        enabled = folderSongs.isNotEmpty()
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_shuffle))
                    }
                    FilterChip(
                        selected = includeSubfolders,
                        onClick = { includeSubfolders = !includeSubfolders },
                        label = { Text(stringResource(R.string.folders_include_subfolders)) }
                    )
                }
            }
            if (subfolders.isNotEmpty()) {
                item(key = "subfolder_title") {
                    Text(
                        stringResource(R.string.folders_subfolders),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                items(subfolders, key = { "sub_$it" }) { name ->
                    val childPath = path + name + "/"
                    val count = songs.count { ScanFilters.normalizeFolder(it.folder).startsWith(childPath) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { path = childPath }.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(stringResource(R.string.count_songs, count), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (folderSongs.isEmpty() && subfolders.isEmpty()) {
                item(key = "empty_folder") {
                    Text(
                        stringResource(R.string.folders_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            if (folderSongs.isNotEmpty()) {
                item(key = "songs_title") {
                    Text(
                        stringResource(R.string.folders_songs),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                items(folderSongs, key = { it.key }) { song ->
                    if (selected.isNotEmpty()) {
                        CompactSongRow(
                            song = song,
                            isCurrent = song.key == player.currentKey,
                            selected = song.key in selected,
                            selectionMode = true,
                            onTap = { vm.onSongTap(song, folderSongs) },
                            onLongPress = { vm.onSongLongPress(song) }
                        )
                    } else {
                        SongRow(
                            song = song,
                            isCurrent = song.key == player.currentKey,
                            isPlaying = player.isPlaying,
                            onTap = { vm.onSongTap(song, folderSongs) },
                            onLongPress = { vm.onSongLongPress(song) }
                        )
                    }
                }
            }
            item(key = "sources_title") {
                Text(
                    stringResource(R.string.folders_sources),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 18.dp, bottom = 4.dp)
                )
            }
            item(key = "scan_mode") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(R.string.folders_scan_mode), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    FilterChip(selected = scanMode == "all", onClick = { vm.setScanMode("all") }, label = { Text(stringResource(R.string.folders_mode_all)) })
                    FilterChip(selected = scanMode == "folders", onClick = { vm.setScanMode("folders") }, label = { Text(stringResource(R.string.folders_mode_folders)) })
                }
            }
            if (rules.isEmpty()) {
                item(key = "rules_empty") {
                    Text(
                        stringResource(R.string.folders_no_rules),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
            items(rules, key = { "rule_${it.id}" }) { rule ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(
                        if (rule.include) Icons.Rounded.Folder else Icons.Rounded.FolderOff,
                        contentDescription = null,
                        tint = if (rule.include) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = vm.library.folderDisplayName(rule.uri),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(if (rule.include) R.string.folders_included else R.string.folders_excluded),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { vm.removeRule(rule.id, rule.uri) }) { Text(stringResource(R.string.folders_remove)) }
                }
            }
            item(key = "add_buttons") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Button(onClick = {
                        pendingInclude = true
                        treePicker.launch(null)
                    }) { Text(stringResource(R.string.folders_add)) }
                    OutlinedButton(onClick = {
                        pendingInclude = false
                        treePicker.launch(null)
                    }) { Text(stringResource(R.string.folders_add_exclude)) }
                }
            }
        }
    }
    if (songs.isEmpty() && rules.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            EmptyState(
                title = stringResource(R.string.empty_library),
                message = stringResource(R.string.folders_empty),
                modifier = Modifier.padding(bottom = 110.dp)
            )
        }
    }
}

