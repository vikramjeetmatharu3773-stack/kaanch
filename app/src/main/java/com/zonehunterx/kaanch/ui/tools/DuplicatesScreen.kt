package com.zonehunterx.kaanch.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.data.repo.DuplicateFinder
import com.zonehunterx.kaanch.data.repo.DuplicateGroup
import com.zonehunterx.kaanch.ui.DeleteConfirmDialog
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.EmptyState
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import com.zonehunterx.kaanch.ui.component.SongRow
import com.zonehunterx.kaanch.ui.component.formatBytes
import com.zonehunterx.kaanch.ui.rememberSongDeleter
import kotlinx.coroutines.withContext

/** Finds likely duplicates (same title/artist or same size + duration) and lets the user delete copies. */
@Composable
fun DuplicatesScreen(vm: MusicViewModel, onBack: () -> Unit) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val deleter = rememberSongDeleter(vm)
    val groups by produceState<List<DuplicateGroup>>(initialValue = emptyList(), songs) {
        value = withContext(AppDispatchers.default) { runCatching { DuplicateFinder.find(songs) }.getOrDefault(emptyList()) }
    }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf(false) }
    val known = remember(groups) { groups.flatMap { g -> g.songs.map { it.key } }.toSet() }
    val effective = selected.intersect(known)
    val chosen = remember(effective, groups) { groups.flatMap { it.songs }.filter { it.key in effective }.distinctBy { it.key } }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.duplicates_title),
            subtitle = if (groups.isEmpty()) null else stringResource(R.string.duplicates_found, groups.size),
            onBack = onBack
        )
        Text(
            text = stringResource(R.string.duplicates_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        if (effective.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(stringResource(R.string.duplicates_selected, effective.size), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { selected = emptySet() }) { Text(stringResource(R.string.action_clear)) }
                Button(onClick = { confirmDelete = true }) { Text(stringResource(R.string.action_delete)) }
            }
        }
        if (groups.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.duplicates_empty_title),
                message = stringResource(R.string.duplicates_empty_message)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)
            ) {
                groups.forEachIndexed { index, group ->
                    item(key = "header_$index") {
                        val reasonRes = if (group.reason == "same_title_artist") R.string.duplicates_reason_title else R.string.duplicates_reason_fingerprint
                        Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp)) {
                            Text(stringResource(reasonRes), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = stringResource(R.string.duplicates_wasted, formatBytes(group.wastedBytes)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(group.songs, key = { "${index}_${it.key}" }) { song ->
                        val isSel = song.key in effective
                        SongRow(
                            song = song,
                            selected = isSel,
                            selectionMode = true,
                            showArt = false,
                            showDuration = true,
                            showFileInfo = true,
                            onTap = { selected = if (isSel) selected - song.key else selected + song.key },
                            onLongPress = { selected = if (isSel) selected - song.key else selected + song.key }
                        )
                    }
                }
            }
        }
    }
    if (confirmDelete) {
        DeleteConfirmDialog(
            count = chosen.size,
            onConfirm = {
                confirmDelete = false
                val toDelete = chosen
                selected = emptySet()
                deleter(toDelete)
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
