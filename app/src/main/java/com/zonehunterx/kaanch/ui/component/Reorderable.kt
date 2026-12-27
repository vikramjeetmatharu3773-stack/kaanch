package com.zonehunterx.kaanch.ui.component

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs

/**
 * Drag-to-reorder column used by the queue sheet, playlist editor and layout editor. The caller
 * renders a drag handle using the [handle] modifier it receives. Rows swap once the finger moves
 * past half a row height. Keep this list non-lazy: it is only used for queues and editor rows.
 */
@Composable
fun <T> ReorderableColumn(
    items: List<T>,
    key: (T) -> Any,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(item: T, index: Int, handle: Modifier, dragging: Boolean) -> Unit
) {
    val density = LocalDensity.current
    val swapPx = with(density) { 44.dp.toPx() }
    var draggingKey by remember { mutableStateOf<Any?>(null) }
    Column(modifier = modifier) {
        items.forEachIndexed { index, item ->
            val k = key(item)
            val dragging = draggingKey == k
            val currentIndex by rememberUpdatedState(index)
            val currentItems by rememberUpdatedState(items)
            val latestOnMove by rememberUpdatedState(onMove)
            var accumulated by remember(k) { mutableFloatStateOf(0f) }
            var rowHeight by remember(k) { mutableFloatStateOf(swapPx) }
            val threshold = if (rowHeight > 1f) rowHeight * 0.5f else swapPx
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { rowHeight = it.height.toFloat() }
                    .zIndex(if (dragging) 2f else 0f)
                    .graphicsLayer { translationY = if (dragging) accumulated else 0f }
            ) {
                val handle = Modifier.pointerInput(k) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            draggingKey = k
                            accumulated = 0f
                        },
                        onDrag = { change, drag ->
                            change.consume()
                            accumulated += drag.y
                            // Swap with the neighbouring row once past half a row height.
                            while (abs(accumulated) > threshold) {
                                val dir = if (accumulated > 0f) 1 else -1
                                val from = currentIndex
                                val to = from + dir
                                if (to !in currentItems.indices) {
                                    accumulated = 0f
                                    break
                                }
                                latestOnMove(from, to)
                                accumulated -= dir * rowHeight
                            }
                        },
                        onDragEnd = {
                            draggingKey = null
                            accumulated = 0f
                        },
                        onDragCancel = {
                            draggingKey = null
                            accumulated = 0f
                        }
                    )
                }
                content(item, index, handle, dragging)
            }
        }
    }
}
