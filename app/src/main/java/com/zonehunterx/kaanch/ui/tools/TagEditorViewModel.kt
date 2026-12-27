package com.zonehunterx.kaanch.ui.tools

import android.app.Application
import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zonehunterx.kaanch.MusicApp
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.media.TagEdits
import com.zonehunterx.kaanch.data.media.TagReader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TagFormState(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArtist: String = "",
    val genre: String = "",
    val composer: String = "",
    val year: String = "",
    val track: String = "",
    val disc: String = "",
    val lyrics: String = "",
    val coverBytes: ByteArray? = null,
    val coverMime: String? = null,
    val existingCover: Boolean = false,
    val coverChanged: Boolean = false,
    val removeCover: Boolean = false
) {
    override fun equals(other: Any?): Boolean = this === other
    override fun hashCode(): Int = System.identityHashCode(this)
}

/**
 * Drives the tag editor: loads the first selected song, builds a diff against it, runs the
 * system write confirmation and the verify-backup-write loop, then updates the library rows.
 * Never writes user audio without the system write request on Android 11+.
 */
class TagEditorViewModel(application: Application) : AndroidViewModel(application) {
    private val app: Application get() = getApplication()
    private val container = (application as MusicApp).container

    private val _songs = MutableStateFlow<List<SongEntity>>(emptyList())
    val songs: StateFlow<List<SongEntity>> = _songs.asStateFlow()
    private val _form = MutableStateFlow(TagFormState())
    val form: StateFlow<TagFormState> = _form.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val _confirmSender = MutableStateFlow<IntentSender?>(null)
    val confirmSender: StateFlow<IntentSender?> = _confirmSender.asStateFlow()
    private val _messageRes = MutableStateFlow<Int?>(null)
    val messageRes: StateFlow<Int?> = _messageRes.asStateFlow()
    private val _finished = MutableStateFlow(false)
    val finished: StateFlow<Boolean> = _finished.asStateFlow()

    private var originalLyrics: String = ""
    private var pendingEdits: TagEdits? = null
    private var remaining: List<SongEntity> = emptyList()
    private var editedCount = 0
    private var failedCount = 0
    private var loadedKey: String = ""

    fun update(transform: (TagFormState) -> TagFormState) {
        _form.value = transform(_form.value)
    }

    fun setCover(bytes: ByteArray, mime: String) {
        _form.value = _form.value.copy(coverBytes = bytes, coverMime = mime, coverChanged = true, removeCover = false)
    }

    fun removeCover() {
        _form.value = _form.value.copy(coverBytes = null, coverMime = null, coverChanged = true, removeCover = true)
    }

    fun consumeMessage() {
        _messageRes.value = null
    }

    fun consumeConfirm() {
        _confirmSender.value = null
    }

    fun consumeFinished() {
        _finished.value = false
    }

    fun load(targets: List<SongEntity>) {
        val first = targets.firstOrNull()
        val signature = targets.joinToString(",") { it.key }
        if (signature == loadedKey && targets.isNotEmpty()) return
        loadedKey = signature
        _songs.value = targets
        if (first == null) {
            _form.value = TagFormState()
            return
        }
        _loading.value = true
        viewModelScope.launch {
            val uri = Uri.parse(first.uri)
            val cover = withContext(AppDispatchers.io) { runCatching { TagReader.readCover(app, uri) }.getOrNull() }
            val lyrics = withContext(AppDispatchers.io) { runCatching { TagReader.readLyrics(app, uri) }.getOrNull().orEmpty() }
            originalLyrics = lyrics
            _form.value = TagFormState(
                title = first.title,
                artist = first.artist,
                album = first.album,
                albumArtist = first.albumArtist,
                genre = first.genre,
                composer = first.composer,
                year = if (first.year > 0) first.year.toString() else "",
                track = if (first.track > 0) first.track.toString() else "",
                disc = if (first.disc > 0) first.disc.toString() else "",
                lyrics = lyrics,
                coverMime = cover?.mime,
                existingCover = cover != null,
                coverBytes = cover?.bytes,
                coverChanged = false,
                removeCover = false
            )
            _loading.value = false
        }
    }

    private fun buildEdits(state: TagFormState, first: SongEntity): TagEdits {
        fun diff(value: String, original: String): String? = value.trim().takeIf { it != original.trim() }
        val year = state.year.trim().toIntOrNull() ?: first.year
        val track = state.track.trim().toIntOrNull() ?: first.track
        val disc = state.disc.trim().toIntOrNull() ?: first.disc
        return TagEdits(
            title = diff(state.title, first.title),
            artist = diff(state.artist, first.artist),
            album = diff(state.album, first.album),
            albumArtist = diff(state.albumArtist, first.albumArtist),
            genre = diff(state.genre, first.genre),
            composer = diff(state.composer, first.composer),
            year = year.takeIf { it != first.year },
            track = track.takeIf { it != first.track },
            disc = disc.takeIf { it != first.disc },
            lyrics = state.lyrics.takeIf { it != originalLyrics },
            cover = if (state.coverChanged && !state.removeCover) state.coverBytes else null,
            coverMime = if (state.coverChanged && !state.removeCover) state.coverMime else null,
            removeCover = state.removeCover
        )
    }

    fun save() {
        if (_busy.value) return
        val targets = _songs.value
        val first = targets.firstOrNull() ?: return
        val state = _form.value
        val edits = buildEdits(state, first)
        val hasChange = edits.title != null || edits.artist != null || edits.album != null ||
            edits.albumArtist != null || edits.genre != null || edits.composer != null ||
            edits.year != null || edits.track != null || edits.disc != null || edits.lyrics != null ||
            edits.cover != null || edits.removeCover
        if (!hasChange) {
            _messageRes.value = R.string.msg_tags_no_change
            return
        }
        pendingEdits = edits
        remaining = targets
        editedCount = 0
        failedCount = 0
        _busy.value = true
        val sender = runCatching { container.tagEditor.requestWrite(targets) }.getOrNull()
        if (sender != null) {
            _confirmSender.value = sender
        } else {
            viewModelScope.launch { processNext() }
        }
    }

    /** Result of the system write/delete confirmation dialog (or the recoverable security prompt). */
    fun onConfirmResult(ok: Boolean) {
        _confirmSender.value = null
        if (!ok) {
            _busy.value = false
            pendingEdits = null
            remaining = emptyList()
            _messageRes.value = R.string.msg_edit_cancelled
            return
        }
        viewModelScope.launch { processNext() }
    }

    private suspend fun processNext() {
        val batch = remaining
        val edits = pendingEdits
        if (batch.isEmpty() || edits == null) {
            finish()
            return
        }
        val outcome = runCatching { container.tagEditor.write(batch, edits) }.getOrNull()
        if (outcome == null) {
            failedCount += batch.size
            finish()
            return
        }
        editedCount += outcome.editedKeys.size
        failedCount += outcome.failedKeys.size
        val applied = batch.filter { it.key in outcome.editedKeys }
        if (applied.isNotEmpty()) {
            runCatching { container.libraryRepository.applyTagEdits(applied, edits, outcome.editedKeys) }
        }
        if (edits.cover != null || edits.removeCover) {
            runCatching { container.artworkLoader.clear() }
        }
        if (outcome.pendingConfirmation != null && outcome.remaining.isNotEmpty()) {
            remaining = outcome.remaining
            _confirmSender.value = outcome.pendingConfirmation
            return
        }
        finish()
    }

    private fun finish() {
        _busy.value = false
        pendingEdits = null
        remaining = emptyList()
        when {
            editedCount > 0 && failedCount > 0 -> _messageRes.value = R.string.msg_tags_partial
            editedCount > 0 -> {
                _messageRes.value = R.string.msg_tags_saved
                _finished.value = true
            }
            else -> _messageRes.value = R.string.msg_tag_write_failed
        }
    }
}
