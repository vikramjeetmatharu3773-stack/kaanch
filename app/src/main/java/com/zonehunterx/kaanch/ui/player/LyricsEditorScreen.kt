package com.zonehunterx.kaanch.ui.player

import android.app.Activity
import android.content.IntentSender
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.media.TagEdits
import com.zonehunterx.kaanch.data.repo.LrcParser
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import com.zonehunterx.kaanch.ui.component.formatTime
import kotlinx.coroutines.withContext

private data class EditableLine(val id: Long, val timeMs: Long?, val text: String)

/** Line-by-line LRC editor: stamp lines at the playhead and write the lyrics back to the tag. */
@Composable
fun LyricsEditorScreen(vm: MusicViewModel, key: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val songMap by vm.songMap.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val song = songMap[key]
    val lines = remember(key) { mutableStateListOf<EditableLine>() }
    var nextId by remember(key) { mutableLongStateOf(1L) }
    var loaded by remember(key) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var trigger by remember { mutableIntStateOf(0) }
    var retryRemaining by remember { mutableStateOf<List<SongEntity>>(emptyList()) }
    var editsToApply by remember { mutableStateOf<TagEdits?>(null) }
    var confirmRequest by remember { mutableStateOf<IntentSender?>(null) }
    var savedCount by remember { mutableIntStateOf(0) }
    var failedCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(key) {
        val target = song ?: return@LaunchedEffect
        val raw = runCatching { vm.lyricsRepo.load(target).raw }.getOrDefault("")
        lines.clear()
        if (raw.isNotBlank()) {
            val parsed = LrcParser.parse(raw)
            if (parsed.lines.isNotEmpty()) {
                parsed.lines.forEach { line -> lines += EditableLine(nextId++, line.timeMs, line.text) }
            } else {
                raw.lines().filter { it.isNotBlank() }.forEach { line -> lines += EditableLine(nextId++, null, line) }
            }
        }
        loaded = true
    }

    val confirmLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        confirmRequest = null
        if (result.resultCode == Activity.RESULT_OK) {
            trigger++
        } else {
            busy = false
            retryRemaining = emptyList()
            editsToApply = null
            vm.notify(R.string.msg_edit_cancelled)
        }
    }

    LaunchedEffect(confirmRequest) {
        val sender = confirmRequest ?: return@LaunchedEffect
        runCatching { confirmLauncher.launch(IntentSenderRequest.Builder(sender).build()) }
            .onFailure {
                confirmRequest = null
                busy = false
                vm.notify(R.string.msg_action_failed)
            }
    }

    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        val target = song ?: return@LaunchedEffect
        val edits = editsToApply ?: return@LaunchedEffect
        val batch = retryRemaining.ifEmpty { listOf(target) }
        val outcome = runCatching { vm.container.tagEditor.write(batch, edits) }.getOrNull()
        if (outcome == null) {
            busy = false
            vm.notify(R.string.msg_tag_write_failed)
            return@LaunchedEffect
        }
        val edited = batch.filter { it.key in outcome.editedKeys }
        if (edited.isNotEmpty()) {
            runCatching { vm.library.applyTagEdits(edited, edits, outcome.editedKeys) }
                .onFailure { vm.notify(R.string.msg_action_failed) }
            savedCount += edited.size
        }
        failedCount += outcome.failedKeys.size
        if (outcome.pendingConfirmation != null && outcome.remaining.isNotEmpty()) {
            retryRemaining = outcome.remaining
            confirmRequest = outcome.pendingConfirmation
            return@LaunchedEffect
        }
        busy = false
        retryRemaining = emptyList()
        editsToApply = null
        if (savedCount > 0) {
            runCatching { vm.container.artworkLoader.clear() }
            vm.notify(R.string.msg_lyrics_saved)
        } else {
            vm.notify(R.string.msg_tag_write_failed)
        }
    }

    fun save() {
        val target = song ?: return
        if (busy) return
        val text = lines.mapNotNull { line ->
            val body = line.text.trim()
            if (body.isEmpty() && line.timeMs == null) null
            else line.timeMs?.let { LrcParser.encodeLine(it, body) } ?: body
        }.joinToString("\n")
        val edits = TagEdits(lyrics = text)
        busy = true
        savedCount = 0
        failedCount = 0
        retryRemaining = listOf(target)
        editsToApply = edits
        val sender = runCatching { vm.container.tagEditor.requestWrite(listOf(target)) }.getOrNull()
        if (sender != null) confirmRequest = sender else trigger++
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.lyrics_editor_title),
            subtitle = song?.let { it.title.ifBlank { it.fileName } },
            onBack = onBack
        )
        if (song == null) {
            Text(
                text = stringResource(R.string.song_not_found),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp)
            )
            return@Column
        }
        if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Text(
                text = stringResource(R.string.lyrics_editor_playhead, formatTime(player.positionMs)),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { vm.playerConnection.playPause() }) {
                Text(stringResource(if (player.isPlaying) R.string.action_pause else R.string.action_play))
            }
            TextButton(onClick = {
                val pos = player.positionMs.coerceAtLeast(0L)
                lines += EditableLine(nextId++, pos, "")
            }) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(4.dp))
                Text(stringResource(R.string.lyrics_editor_add_line))
            }
        }
        if (!loaded) {
            Text(stringResource(R.string.lyrics_editor_loading), modifier = Modifier.padding(16.dp))
        } else if (lines.isEmpty()) {
            Text(
                text = stringResource(R.string.lyrics_editor_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp)
        ) {
            itemsIndexed(lines, key = { _, line -> line.id }) { index, line ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                ) {
                    OutlinedTextField(
                        value = line.text,
                        onValueChange = { value -> lines[index] = line.copy(text = value) },
                        label = { Text(line.timeMs?.let { formatTime(it) } ?: stringResource(R.string.lyrics_editor_untimed)) },
                        modifier = Modifier.weight(1f),
                        maxLines = 3
                    )
                    IconButton(onClick = {
                        lines[index] = line.copy(timeMs = player.positionMs.coerceAtLeast(0L))
                    }) {
                        Icon(Icons.Rounded.Timer, contentDescription = stringResource(R.string.lyrics_editor_stamp))
                    }
                    IconButton(onClick = { lines.removeAt(index) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.action_delete))
                    }
                }
            }
            item {
                TextButton(onClick = { lines += EditableLine(nextId++, null, "") }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(stringResource(R.string.lyrics_editor_add_line))
                }
                Spacer(Modifier.height(12.dp))
            }
        }
        Button(
            onClick = { save() },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Text(stringResource(if (busy) R.string.state_saving else R.string.action_save))
        }
    }
    if (failedCount > 0) {
        Text(
            text = stringResource(R.string.lyrics_editor_partial_fail, failedCount),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
    if (false) AppDispatchers.io
    if (false) context
}

@Suppress("unused")
private suspend fun noopIo(block: suspend () -> Unit) = withContext(AppDispatchers.io) { block() }
