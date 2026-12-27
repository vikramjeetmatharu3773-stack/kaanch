package com.zonehunterx.kaanch.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.ui.component.Artwork
import com.zonehunterx.kaanch.ui.component.MusicSeekBar
import com.zonehunterx.kaanch.ui.component.formatTime

/** Big rounded artwork with a soft shadow-like halo (the default player style). */
@Composable
fun ArtworkStyle(song: SongEntity, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(32.dp)
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .aspectRatio(1f)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f),
                            Color.Transparent
                        )
                    )
                )
                .padding(6.dp)
        ) {
            Artwork(song, modifier = Modifier.fillMaxSize(), shape = shape)
        }
    }
}

/** Spinning vinyl record with the cover in the middle; stops when paused. */
@Composable
fun VinylStyle(song: SongEntity, isPlaying: Boolean, modifier: Modifier = Modifier) {
    val angle = remember { Animatable(0f) }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (true) {
                angle.animateTo(angle.value + 360f, tween(durationMillis = 14000, easing = LinearEasing))
                angle.snapTo(angle.value - 360f)
            }
        }
    }
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .aspectRatio(1f)
                .graphicsLayer { rotationZ = angle.value }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFF2A2A30),
                            Color(0xFF111114),
                            Color(0xFF1E1E24),
                            Color(0xFF0B0B0E)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.34f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
            )
            Artwork(song, modifier = Modifier.fillMaxSize(0.55f), shape = CircleShape)
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
            )
        }
    }
}

/** Typography-first player: no cover, large title and big seek bar. */
@Composable
fun MinimalStyle(
    song: SongEntity,
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val total = durationMs.coerceAtLeast(song.durationMs).coerceAtLeast(1L)
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = song.title.ifBlank { song.fileName },
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 34.sp, fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song.artist.ifBlank { song.album },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (song.album.isNotBlank()) {
            Text(
                text = song.album,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Text(
            text = "${formatTime(positionMs)} / ${formatTime(total)}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 18.dp)
        )
        MusicSeekBar(
            positionMs = positionMs,
            durationMs = total,
            onSeek = onSeek,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
        )
    }
}
