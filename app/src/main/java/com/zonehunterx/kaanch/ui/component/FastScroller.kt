package com.zonehunterx.kaanch.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Draggable fast scrollbar with a letter bubble. [letters] is a sorted list of first index per
 * letter (for example A to 0, B to 14) and [totalItems] is the LazyColumn item count.
 */
@Composable
fun FastScroller(
    listState: LazyListState,
    letters: List<Pair<Char, Int>>,
    totalItems: Int,
    modifier: Modifier = Modifier
) {
    if (letters.isEmpty() || totalItems <= 1) return
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val thumbHeight = 28.dp
    val width = 40.dp
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var bubble by remember { mutableStateOf<Char?>(null) }

    fun letterFor(fraction: Float): Char {
        val index = (fraction * (totalItems - 1)).roundToInt()
        return letters.lastOrNull { it.second <= index }?.first ?: letters.first().first
    }

    BoxWithConstraints(modifier = modifier.fillMaxHeight().width(width)) {
        val travel = (maxHeight - thumbHeight).coerceAtLeast(0.dp)
        val listFraction = (listState.firstVisibleItemIndex.toFloat() / (totalItems - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
        val fraction = dragFraction ?: listFraction
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(4.dp)
                .fillMaxHeight(0.86f)
                .clip(RoundedCornerShape50)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = travel * fraction)
                .size(width = 8.dp, height = thumbHeight)
                .clip(RoundedCornerShape50)
                .background(MaterialTheme.colorScheme.primary)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(letters, totalItems) {
                    fun handle(y: Float) {
                        val f = (y / size.height).coerceIn(0f, 1f)
                        dragFraction = f
                        bubble = letterFor(f)
                        val target = (f * (totalItems - 1)).roundToInt().coerceIn(0, totalItems - 1)
                        scope.launch { listState.scrollToItem(target) }
                    }
                    detectDragGestures(
                        onDragStart = { pos -> handle(pos.y) },
                        onDrag = { change, _ ->
                            change.consume()
                            handle(change.position.y)
                        },
                        onDragEnd = {
                            dragFraction = null
                            scope.launch {
                                delay(650)
                                bubble = null
                            }
                        },
                        onDragCancel = {
                            dragFraction = null
                            bubble = null
                        }
                    )
                }
        )
        val shown = bubble
        if (shown != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 34.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = shown.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

private val RoundedCornerShape50 = CircleShape
