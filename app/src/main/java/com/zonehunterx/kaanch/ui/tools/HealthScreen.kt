package com.zonehunterx.kaanch.ui.tools

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.repo.BrokenFile
import com.zonehunterx.kaanch.data.repo.HealthReport
import com.zonehunterx.kaanch.data.repo.MissingMetadata
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import com.zonehunterx.kaanch.ui.component.SongRow

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
    )
}

@Composable
private fun problemLabel(problem: String): String = when (problem) {
    "cannot_open" -> stringResource(R.string.health_problem_cannot_open)
    "empty" -> stringResource(R.string.health_problem_empty)
    "duration" -> stringResource(R.string.health_problem_duration)
    else -> problem
}

@Composable
private fun fieldLabel(field: String): String = when (field) {
    "title" -> stringResource(R.string.tag_title)
    "artist" -> stringResource(R.string.tag_artist)
    "album" -> stringResource(R.string.tag_album)
    "year" -> stringResource(R.string.tag_year)
    "genre" -> stringResource(R.string.tag_genre)
    else -> field
}

/** Library health report: missing metadata, files that no longer open and entries kept as missing. */
@Composable
fun HealthScreen(vm: MusicViewModel, onBack: () -> Unit) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val allSongs by vm.allSongs.collectAsStateWithLifecycle()
    var tick by remember { mutableIntStateOf(0) }
    val report by produceState<HealthReport?>(initialValue = null, songs, allSongs, tick) {
        value = runCatching {
            vm.container.healthReportBuilder.build(songs, allSongs.filter { !it.present })
        }.getOrNull()
    }
    var showAllMetadata by remember { mutableIntStateOf(40) }
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.health_title),
            onBack = onBack,
            actions = {
                IconButton(onClick = { tick++; showAllMetadata = 40 }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.action_refresh), modifier = Modifier.size(22.dp))
                }
            }
        )
        val current = report
        if (current == null) {
            Text(stringResource(R.string.health_loading), modifier = Modifier.padding(16.dp))
            return@Column
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)
        ) {
            item(key = "summary") {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(
                        text = stringResource(R.string.health_checked, current.checkedFiles),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (current.isHealthy) {
                        Text(
                            text = stringResource(R.string.health_healthy),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }

            if (current.missingFiles.isNotEmpty()) {
                item(key = "missing_files_header") {
                    SectionHeader(stringResource(R.string.health_missing_files, current.missingFiles.size))
                }
                items(current.missingFiles, key = { "mf_${it.key}" }) { song ->
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                        Text(song.title.ifBlank { song.fileName }, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = song.uri,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }

            if (current.brokenFiles.isNotEmpty()) {
                item(key = "broken_header") {
                    SectionHeader(stringResource(R.string.health_broken, current.brokenFiles.size))
                }
                items(current.brokenFiles, key = { "bf_${it.song.key}" }) { broken: BrokenFile ->
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                        SongRow(song = broken.song, showArt = false, showDuration = true, showFileInfo = true)
                        Text(
                            text = stringResource(R.string.health_problem, problemLabel(broken.problem)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(start = 20.dp, bottom = 4.dp)
                        )
                    }
                }
            }

            if (current.missingMetadata.isNotEmpty()) {
                item(key = "metadata_header") {
                    SectionHeader(stringResource(R.string.health_missing_metadata, current.missingMetadata.size))
                }
                items(current.missingMetadata.take(showAllMetadata), key = { "mm_${it.song.key}" }) { entry: MissingMetadata ->
                    val fieldLabels = entry.fields.map { field ->
                        when (field) {
                            "title" -> stringResource(R.string.tag_title)
                            "artist" -> stringResource(R.string.tag_artist)
                            "album" -> stringResource(R.string.tag_album)
                            "year" -> stringResource(R.string.tag_year)
                            "genre" -> stringResource(R.string.tag_genre)
                            else -> field
                        }
                    }
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                        SongRow(song = entry.song, showArt = false, showDuration = false)
                        Text(
                            text = stringResource(R.string.health_missing_fields, fieldLabels.joinToString(", ")),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 20.dp, bottom = 4.dp)
                        )
                    }
                }
                if (current.missingMetadata.size > showAllMetadata) {
                    item(key = "metadata_more") {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Text(
                                text = stringResource(R.string.health_more, current.missingMetadata.size - showAllMetadata),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            androidx.compose.material3.TextButton(onClick = { showAllMetadata += 80 }) {
                                Text(stringResource(R.string.health_show_more))
                            }
                        }
                    }
                }
            }

            item(key = "hint") {
                Text(
                    text = stringResource(R.string.health_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                )
            }
        }
    }
}

@Suppress("unused")
private fun keepEntity(song: SongEntity) = song.key
