package com.zonehunterx.kaanch.ui.tools

import android.app.Activity
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import com.zonehunterx.kaanch.ui.decodeKeys
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val MAX_COVER_BYTES = 5 * 1024 * 1024

private suspend fun readCoverBytes(context: android.content.Context, uri: Uri): ByteArray? = withContext(AppDispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                if (out.size() + read > MAX_COVER_BYTES) return@use null
                out.write(buffer, 0, read)
            }
            if (out.size() == 0) null else out.toByteArray()
        }
    }.getOrNull()
}

@Composable
private fun TagField(label: String, value: String, singleLine: Boolean = true, minLines: Int = 1, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = minLines,
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
    )
}

/** Edits title/artist/album/year/genre/composer/track/disc/lyrics/cover for the chosen songs. */
@Composable
fun TagEditorScreen(vm: MusicViewModel, rawKeys: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tagVm: TagEditorViewModel = viewModel()
    val songMap by vm.songMap.collectAsStateWithLifecycle()
    val selected by vm.selectedKeys.collectAsStateWithLifecycle()
    val targets by tagVm.songs.collectAsStateWithLifecycle()
    val form by tagVm.form.collectAsStateWithLifecycle()
    val loading by tagVm.loading.collectAsStateWithLifecycle()
    val busy by tagVm.busy.collectAsStateWithLifecycle()
    val sender by tagVm.confirmSender.collectAsStateWithLifecycle()
    val messageRes by tagVm.messageRes.collectAsStateWithLifecycle()
    val finished by tagVm.finished.collectAsStateWithLifecycle()
    val fixedKeys = remember(rawKeys) { if (rawKeys.isNullOrBlank()) null else decodeKeys(rawKeys) }

    LaunchedEffect(fixedKeys, selected, songMap) {
        if (songMap.isEmpty()) return@LaunchedEffect
        val list = if (fixedKeys != null) fixedKeys.mapNotNull { songMap[it] }
        else songMap.values.filter { it.key in selected }.sortedBy { it.title.lowercase() }
        if (list.isNotEmpty()) tagVm.load(list)
    }

    val confirmLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        tagVm.onConfirmResult(result.resultCode == Activity.RESULT_OK)
    }
    LaunchedEffect(sender) {
        val s = sender ?: return@LaunchedEffect
        tagVm.consumeConfirm()
        runCatching { confirmLauncher.launch(IntentSenderRequest.Builder(s).build()) }
            .onFailure { tagVm.onConfirmResult(false) }
    }
    LaunchedEffect(messageRes) {
        val res = messageRes ?: return@LaunchedEffect
        tagVm.consumeMessage()
        vm.notify(res)
    }
    LaunchedEffect(finished) {
        if (finished) {
            tagVm.consumeFinished()
            vm.clearSelection()
            onBack()
        }
    }

    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bytes = readCoverBytes(context, uri)
                if (bytes == null) {
                    vm.notify(R.string.msg_cover_failed)
                } else {
                    val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull() ?: "image/jpeg"
                    tagVm.setCover(bytes, mime)
                }
            }
        }
    }

    val preview by produceState<ImageBitmap?>(initialValue = null, form.coverBytes) {
        val bytes = form.coverBytes
        value = if (bytes == null) null else withContext(AppDispatchers.IO) {
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.tag_editor_title),
            subtitle = if (targets.size > 1) stringResource(R.string.tag_editor_multi, targets.size) else targets.firstOrNull()?.fileName,
            onBack = onBack
        )
        if (busy || loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        if (targets.isEmpty() && !loading) {
            Text(
                text = stringResource(R.string.tag_editor_no_selection),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
            return@Column
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                if (preview != null) {
                    Image(
                        bitmap = preview ?: return@Row,
                        contentDescription = stringResource(R.string.tag_editor_cover),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(96.dp).clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Text(
                        text = stringResource(if (form.removeCover) R.string.tag_editor_cover_removed else R.string.tag_editor_no_cover),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(96.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { runCatching { coverPicker.launch(arrayOf("image/*")) } },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.tag_editor_pick_cover)) }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { tagVm.removeCover() },
                        enabled = !busy && (form.existingCover || form.coverChanged) && !form.removeCover,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.tag_editor_remove_cover)) }
                }
            }
            TagField(stringResource(R.string.tag_title), form.title) { v -> tagVm.update { it.copy(title = v) } }
            TagField(stringResource(R.string.tag_artist), form.artist) { v -> tagVm.update { it.copy(artist = v) } }
            TagField(stringResource(R.string.tag_album), form.album) { v -> tagVm.update { it.copy(album = v) } }
            TagField(stringResource(R.string.tag_album_artist), form.albumArtist) { v -> tagVm.update { it.copy(albumArtist = v) } }
            TagField(stringResource(R.string.tag_genre), form.genre) { v -> tagVm.update { it.copy(genre = v) } }
            TagField(stringResource(R.string.tag_composer), form.composer) { v -> tagVm.update { it.copy(composer = v) } }
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                    TagField(stringResource(R.string.tag_year), form.year) { v -> tagVm.update { it.copy(year = v.filter { c -> c.isDigit() }.take(4)) } }
                }
                Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                    TagField(stringResource(R.string.tag_track), form.track) { v -> tagVm.update { it.copy(track = v.filter { c -> c.isDigit() }.take(4)) } }
                }
                Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                    TagField(stringResource(R.string.tag_disc), form.disc) { v -> tagVm.update { it.copy(disc = v.filter { c -> c.isDigit() }.take(3)) } }
                }
            }
            TagField(
                label = stringResource(R.string.tag_lyrics),
                value = form.lyrics,
                singleLine = false,
                minLines = 4,
                onChange = { v -> tagVm.update { it.copy(lyrics = v) } }
            )
            if (targets.size > 1) {
                Text(
                    text = stringResource(R.string.tag_editor_multi_hint, targets.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            Button(
                onClick = { tagVm.save() },
                enabled = !busy && !loading,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            ) { Text(stringResource(if (busy) R.string.state_saving else R.string.action_save)) }
            Text(
                text = stringResource(R.string.tag_editor_write_notice),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
