package com.zonehunterx.kaanch.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.repo.SmartCondition
import com.zonehunterx.kaanch.data.repo.SmartPlaylistEngine
import com.zonehunterx.kaanch.data.repo.SmartRules
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import com.zonehunterx.kaanch.ui.updateSmartRules

private fun smartFieldLabel(field: String): Int = when (field) {
    "genre" -> R.string.smart_field_genre
    "year" -> R.string.smart_field_year
    "artist" -> R.string.smart_field_artist
    "album" -> R.string.smart_field_album
    "title" -> R.string.smart_field_title
    "folder" -> R.string.smart_field_folder
    "plays" -> R.string.smart_field_plays
    "rating" -> R.string.smart_field_rating
    "favorite" -> R.string.smart_field_favorite
    "addedDaysAgo" -> R.string.smart_field_added_days
    "durationSec" -> R.string.smart_field_duration
    else -> R.string.smart_field_title
}

private fun smartOpLabel(op: String): Int = when (op) {
    "eq" -> R.string.smart_op_eq
    "ne" -> R.string.smart_op_ne
    "contains" -> R.string.smart_op_contains
    "notContains" -> R.string.smart_op_not_contains
    "gt" -> R.string.smart_op_gt
    "lt" -> R.string.smart_op_lt
    "between" -> R.string.smart_op_between
    else -> R.string.smart_op_eq
}

private val sortChoices = listOf("title", "artist", "album", "year", "plays", "rating", "addedDaysAgo", "durationSec")

/** Builds or edits a smart playlist from conditions, with a live preview from the local library. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartEditorScreen(vm: MusicViewModel, playlistId: Long, onBack: () -> Unit) {
    val playlistFlow = remember(playlistId) { vm.playlistsRepo.observePlaylist(playlistId) }
    val playlist by playlistFlow.collectAsStateWithLifecycle(initialValue = null)
    val songs by vm.songs.collectAsStateWithLifecycle()
    val users by vm.userMap.collectAsStateWithLifecycle()
    val plays by vm.playCounts.collectAsStateWithLifecycle()
    var rules by remember { mutableStateOf<SmartRules?>(null) }
    var limitText by remember { mutableStateOf("") }

    LaunchedEffect(playlist?.id) {
        val p = playlist
        if (p != null && rules == null) {
            val decoded = SmartPlaylistEngine.decode(p.smartRulesJson) ?: SmartRules()
            rules = decoded
            limitText = if (decoded.limit > 0) decoded.limit.toString() else ""
        }
    }
    val current = rules
    val preview = remember(songs, users, plays, current) {
        if (current == null) emptyList() else SmartPlaylistEngine.evaluate(songs, current, users, plays)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = playlist?.name ?: stringResource(R.string.new_smart_playlist),
            subtitle = stringResource(R.string.smart_rule_count, current?.conditions?.size ?: 0),
            onBack = onBack,
            actions = {
                Button(onClick = {
                    val r = current ?: return@Button
                    vm.updateSmartRules(playlistId, r)
                }) { Text(stringResource(R.string.action_save)) }
            }
        )
        if (current == null) {
            Text(
                stringResource(R.string.loading),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(20.dp)
            )
            return@Column
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "match") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.smart_match), style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(80.dp))
                    FilterChip(selected = current.matchAll, onClick = { rules = current.copy(matchAll = true) }, label = { Text(stringResource(R.string.smart_match_all)) }, modifier = Modifier.padding(end = 8.dp))
                    FilterChip(selected = !current.matchAll, onClick = { rules = current.copy(matchAll = false) }, label = { Text(stringResource(R.string.smart_match_any)) })
                }
            }
            items(current.conditions.size, key = { "cond_$it" }) { index ->
                val cond = current.conditions[index]
                fun update(c: SmartCondition) {
                    rules = current.copy(conditions = current.conditions.toMutableList().apply { set(index, c) })
                }
                androidx.compose.material3.Card(colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.smart_condition, index + 1), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                rules = current.copy(conditions = current.conditions.toMutableList().apply { removeAt(index) })
                            }) { Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_remove)) }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SmartPlaylistEngine.fields.forEach { field ->
                                FilterChip(selected = cond.field == field, onClick = { update(cond.copy(field = field)) }, label = { Text(stringResource(smartFieldLabel(field))) })
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SmartPlaylistEngine.ops.forEach { op ->
                                FilterChip(selected = cond.op == op, onClick = { update(cond.copy(op = op)) }, label = { Text(stringResource(smartOpLabel(op))) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = cond.value,
                                onValueChange = { update(cond.copy(value = it)) },
                                label = { Text(stringResource(R.string.smart_value)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                            )
                            if (cond.op == "between") {
                                OutlinedTextField(
                                    value = cond.value2,
                                    onValueChange = { update(cond.copy(value2 = it)) },
                                    label = { Text(stringResource(R.string.smart_value2)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
            item(key = "add") {
                OutlinedButton(onClick = {
                    rules = current.copy(conditions = current.conditions + SmartCondition(field = "genre", op = "eq", value = ""))
                }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.smart_add_condition)) }
            }
            item(key = "sort") {
                Text(stringResource(R.string.smart_sort_by), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    sortChoices.forEach { field ->
                        FilterChip(
                            selected = current.sortField == field,
                            onClick = { rules = current.copy(sortField = field) },
                            label = { Text(stringResource(smartFieldLabel(field))) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.sort_descending), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = current.sortDescending, onCheckedChange = { rules = current.copy(sortDescending = it) })
                }
            }
            item(key = "limit") {
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { text ->
                        limitText = text.filter { it.isDigit() }.take(4)
                        val n = limitText.toIntOrNull() ?: 0
                        rules = current.copy(limit = n.coerceAtLeast(0))
                    },
                    label = { Text(stringResource(R.string.smart_limit)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item(key = "preview_title") {
                Text(
                    text = stringResource(R.string.smart_preview, preview.size),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(preview.take(50), key = { "preview_${it.key}" }) { song: SongEntity ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(song.title.ifBlank { song.fileName }, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (preview.isEmpty()) {
                item(key = "preview_empty") {
                    Text(
                        stringResource(R.string.smart_preview_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
