package com.zonehunterx.kaanch.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.ui.glass.GlassSurface

/**
 * The one bold glass element: artwork, title/artist, play/pause and next. Swipe up opens the full
 * player; left/right follow the gesture.miniSwipe setting (skip, open or none).
 */
@Composable
fun MiniPlayer(
    song: SongEntity,
    isPlaying: Boolean,
    progress: Float,
    swipeMode: String,
    useGlass: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val threshold = with(density) { 48.dp.toPx() }
    var dx by remember { mutableFloatStateOf(0f) }
    var dy by remember { mutableFloatStateOf(0f) }
    val swipe = resolveSwipeGesture(swipeMode)
    val latestOpen by rememberUpdatedState(onOpen)
    val latestNext by rememberUpdatedState(onNext)
    val latestPrev by rememberUpdatedState(onPrevious)
    val shape = RoundedCornerShape(32.dp)
    val body: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen)
                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Artwork(song, modifier = Modifier.size(46.dp), shape = RoundedCornerShape(14.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title.ifBlank { song.fileName },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = song.artist.ifBlank { song.album },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onPrevious) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.graphicsLayer { scaleX = -1f })
                }
                IconButton(onClick = onToggle) {
                    Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = null)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }
    val gestureModifier = Modifier.pointerInput(swipe) {
        detectDragGestures(
            onDragEnd = {
                if (dy < -threshold) latestOpen()
                else if (dx < -threshold) {
                    when (swipe) {
                        GestureAction.SKIP, GestureAction.PLAY_NEXT -> latestNext()
                        GestureAction.OPEN -> latestOpen()
                        else -> Unit
                    }
                } else if (dx > threshold) {
                    when (swipe) {
                        GestureAction.SKIP, GestureAction.PLAY_NEXT -> latestPrev()
                        GestureAction.OPEN -> latestOpen()
                        else -> Unit
                    }
                }
                dx = 0f
                dy = 0f
            },
            onDrag = { change, drag ->
                change.consume()
                dx += drag.x
                dy += drag.y
            }
        )
    }
    Box(modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp).then(gestureModifier)) {
        if (useGlass) {
            GlassSurface(modifier = Modifier.fillMaxWidth(), shape = shape) { body() }
        } else {
            Box(modifier = Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surface)) { body() }
        }
    }
}
