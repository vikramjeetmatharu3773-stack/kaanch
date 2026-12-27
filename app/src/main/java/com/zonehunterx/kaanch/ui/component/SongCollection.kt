package com.zonehunterx.kaanch.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.db.SongUserEntity
import com.zonehunterx.kaanch.data.prefs.Settings

/** Gesture names resolved from settings (kept here so list screens stay small). */
enum class RowSwipeKind { PLAY_NEXT, ENQUEUE, FAVORITE }

fun rowSwipeFromMode(mode: String): RowSwipeKind? = when (mode) {
    "playNext" -> RowSwipeKind.PLAY_NEXT
    "enqueue" -> RowSwipeKind.ENQUEUE
    "favorite" -> RowSwipeKind.FAVORITE
    else -> null
}

fun rowSwipeIcon(kind: RowSwipeKind): ImageVector = when (kind) {
    RowSwipeKind.PLAY_NEXT -> Icons.Rounded.QueuePlayNext
    RowSwipeKind.ENQUEUE -> Icons.Rounded.PlaylistAdd
    RowSwipeKind.FAVORITE -> Icons.Rounded.Favorite
}

/** Builds fast-scroll letters from songs in their current display order. */
fun songLetters(songs: List<SongEntity>): List<Pair<Char, Int>> {
    val out = ArrayList<Pair<Char, Int>>()
    var last: Char? = null
    songs.forEachIndexed { index, song ->
        val letter = indexLetter(song.title.ifBlank { song.fileName })
        if (letter != last) {
            out += letter to index
            last = letter
        }
    }
    return out
}

/**
 * Reusable lazy song list with stable keys, swipe gestures, selection, fast scroller and optional
 * header. Used by group, playlist, tag, search and collection screens.
 */
@Composable
fun SongCollection(
    songs: List<SongEntity>,
    playingKey: String?,
    isPlaying: Boolean,
    users: Map<String, SongUserEntity>,
    settings: Settings,
    selectedKeys: Set<String>,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    emptyContent: (@Composable () -> Unit)? = null,
    listMode: String = "list",
    fastScroll: Boolean = true,
    onTap: (SongEntity) -> Unit,
    onLongPress: (SongEntity) -> Unit,
    onMore: (SongEntity) -> Unit = {},
    onSwipe: (RowSwipeKind, SongEntity) -> Unit = { _, _ -> }
) {
    val listState = rememberLazyListState()
    val letters = remember(songs) { songLetters(songs) }
    val swipeRight = remember(settings.str("gesture.rowSwipeRight")) { rowSwipeFromMode(settings.str("gesture.rowSwipeRight")) }
    val swipeLeft = remember(settings.str("gesture.rowSwipeLeft")) { rowSwipeFromMode(settings.str("gesture.rowSwipeLeft")) }
    val showArt = settings.bool("list.showArt")
    val showDuration = settings.bool("list.showDuration")
    val showFileInfo = settings.bool("list.showFileInfo")
    val selectionMode = selectedKeys.isNotEmpty()
    val dense = listMode == "compact"

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 4.dp, end = 4.dp, bottom = 120.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (header != null) item(key = "__header") { header() }
            if (songs.isEmpty() && emptyContent != null) {
                item(key = "__empty") { emptyContent() }
            }
            items(songs, key = { it.key }) { song ->
                val selected = song.key in selectedKeys
                val current = song.key == playingKey
                val rowModifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = if (dense) 1.dp else 2.dp)
                val body: @Composable () -> Unit = {
                    if (dense) {
                        CompactSongRow(
                            song = song,
                            isCurrent = current,
                            selected = selected,
                            selectionMode = selectionMode,
                            onTap = { onTap(song) },
                            onLongPress = { onLongPress(song) }
                        )
                    } else {
                        SongRow(
                            song = song,
                            isCurrent = current,
                            isPlaying = isPlaying,
                            selected = selected,
                            selectionMode = selectionMode,
                            showArt = showArt,
                            showDuration = showDuration,
                            showFileInfo = showFileInfo,
                            onTap = { onTap(song) },
                            onLongPress = { onLongPress(song) },
                            onMore = { onMore(song) }
                        )
                    }
                }
                if (selectionMode || dense || (swipeLeft == null && swipeRight == null)) {
                    Box(rowModifier) { body() }
                } else {
                    SwipeActionBox(
                        onSwipeLeft = swipeLeft?.let { { onSwipe(it, song) } },
                        onSwipeRight = swipeRight?.let { { onSwipe(it, song) } },
                        leftIcon = swipeLeft?.let { rowSwipeIcon(it) },
                        rightIcon = swipeRight?.let { rowSwipeIcon(it) },
                        leftTint = if (swipeLeft == RowSwipeKind.FAVORITE) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        rightTint = if (swipeRight == RowSwipeKind.FAVORITE) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = rowModifier
                    ) { body() }
                }
            }
        }
        if (fastScroll && letters.size > 3 && songs.isNotEmpty() && !dense) {
            FastScroller(
                listState = listState,
                letters = letters,
                totalItems = songs.size,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 2.dp, bottom = 60.dp)
            )
        }
    }
}
