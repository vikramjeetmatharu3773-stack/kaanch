package com.zonehunterx.kaanch.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/**
 * Seek bar that follows playback position unless the user is dragging, then commits once on release.
 */
@Composable
fun MusicSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary
) {
    val max = durationMs.coerceAtLeast(1L).toFloat()
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val shown = if (dragging) dragValue else positionMs.coerceIn(0L, durationMs.coerceAtLeast(0L)).toFloat()
    Slider(
        value = shown.coerceIn(0f, max),
        onValueChange = { dragging = true; dragValue = it },
        onValueChangeFinished = {
            if (dragging) onSeek(dragValue.toLong())
            dragging = false
        },
        valueRange = 0f..max,
        enabled = enabled,
        modifier = modifier,
        colors = SliderDefaults.colors(
            thumbColor = accent,
            activeTrackColor = accent,
            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
        )
    )
}
