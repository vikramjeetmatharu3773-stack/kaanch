package com.zonehunterx.kaanch.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/** What a swipe or double tap does. Values match the setting values in docs/04-SETTINGS.md. */
enum class GestureAction { NONE, PLAY_NEXT, ENQUEUE, FAVORITE, OPEN, PLAY_PAUSE, SKIP }

fun resolveSwipeGesture(mode: String): GestureAction = when (mode) {
    "playNext" -> GestureAction.PLAY_NEXT
    "enqueue" -> GestureAction.ENQUEUE
    "favorite" -> GestureAction.FAVORITE
    "open" -> GestureAction.OPEN
    "playPause", "playpause" -> GestureAction.PLAY_PAUSE
    "skip" -> GestureAction.SKIP
    else -> GestureAction.NONE
}

/**
 * Horizontal swipe container used for song rows. Swiping right triggers [onSwipeRight] and
 * swiping left triggers [onSwipeLeft] once the drag passes the threshold. Every swipe action also
 * has a visible button elsewhere in the app.
 */
@Composable
fun SwipeActionBox(
    onSwipeLeft: (() -> Unit)? = null,
    onSwipeRight: (() -> Unit)? = null,
    leftIcon: ImageVector? = null,
    rightIcon: ImageVector? = null,
    leftTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    rightTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val threshold = with(density) { 72.dp.toPx() }
    val maxDrag = with(density) { 96.dp.toPx() }
    var offset by remember { mutableFloatStateOf(0f) }
    val latestLeft by rememberUpdatedState(onSwipeLeft)
    val latestRight by rememberUpdatedState(onSwipeRight)
    val enabled = onSwipeLeft != null || onSwipeRight != null
    Box(
        modifier = modifier.then(
            if (enabled) {
                Modifier.pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = {
                            if (offset >= threshold && latestRight != null) latestRight?.invoke()
                            else if (offset <= -threshold && latestLeft != null) latestLeft?.invoke()
                            offset = 0f
                        },
                        onDragCancel = { offset = 0f },
                        onDrag = { change, drag ->
                            change.consume()
                            val next = (offset + drag.x).coerceIn(-maxDrag, maxDrag)
                            // Only move when the gesture direction is allowed.
                            offset = when {
                                next > 0f && latestRight == null -> 0f
                                next < 0f && latestLeft == null -> 0f
                                else -> next
                            }
                        }
                    )
                }
            } else Modifier
        )
    ) {
        if (offset > 8f && rightIcon != null) {
            Row(modifier = Modifier.align(Alignment.CenterStart).padding(start = 14.dp).size(32.dp).clip(CircleShape).background(rightTint.copy(alpha = 0.2f)), verticalAlignment = Alignment.CenterVertically) {
                Icon(rightIcon, contentDescription = null, tint = rightTint, modifier = Modifier.padding(5.dp))
            }
        }
        if (offset < -8f && leftIcon != null) {
            Box(modifier = Modifier.align(Alignment.CenterEnd).padding(end = 14.dp).size(32.dp).clip(CircleShape).background(leftTint.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                Icon(leftIcon, contentDescription = null, tint = leftTint, modifier = Modifier.padding(5.dp))
            }
        }
        Box(modifier = Modifier.graphicsLayer { translationX = offset }, content = content)
    }
}

/** Double tap wrapper for artwork; single tap and long press stay optional. */
@Composable
fun DoubleTapBox(
    onDoubleTap: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val dbl by rememberUpdatedState(onDoubleTap)
    val tap by rememberUpdatedState(onTap)
    val long by rememberUpdatedState(onLongPress)
    Box(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(
                onDoubleTap = { if (dbl != null) dbl?.invoke() },
                onTap = { if (tap != null) tap?.invoke() },
                onLongPress = { if (long != null) long?.invoke() }
            )
        },
        content = content
    )
}
