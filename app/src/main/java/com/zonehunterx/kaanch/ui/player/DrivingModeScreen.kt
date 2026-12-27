package com.zonehunterx.kaanch.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.Artwork
import com.zonehunterx.kaanch.ui.component.MusicSeekBar
import com.zonehunterx.kaanch.ui.component.formatTime
import com.zonehunterx.kaanch.ui.glass.GlassSurface

/** Large-print, high-contrast playback controls for use while driving. */
@Composable
fun DrivingModeScreen(vm: MusicViewModel, onBack: () -> Unit) {
    val view = LocalView.current
    val player by vm.player.collectAsStateWithLifecycle()
    val songMap by vm.songMap.collectAsStateWithLifecycle()
    val song = player.currentKey?.let { songMap[it] }
    val scheme = MaterialTheme.colorScheme

    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = previous }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), modifier = Modifier.size(32.dp))
            }
            Text(
                text = stringResource(R.string.driving_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.size(56.dp))
        }

        Spacer(Modifier.height(24.dp))
        if (song == null) {
            Text(
                text = stringResource(R.string.player_nothing_playing),
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(32.dp)
            )
        } else {
            Artwork(song = song, modifier = Modifier.size(220.dp), shape = MaterialTheme.shapes.extraLarge)
            Spacer(Modifier.height(24.dp))
            Text(
                text = song.title.ifBlank { song.fileName },
                style = MaterialTheme.typography.headlineLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = song.artist.ifBlank { stringResource(R.string.unknown_artist) },
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
            Spacer(Modifier.height(28.dp))

            GlassSurface(
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    MusicSeekBar(
                        positionMs = player.positionMs,
                        durationMs = player.durationMs,
                        onSeek = { vm.playerConnection.seekTo(it) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatTime(player.positionMs), style = MaterialTheme.typography.labelLarge)
                        Text(formatTime(player.durationMs), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(Modifier.height(28.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                BigRoundButton(Icons.Rounded.SkipPrevious, stringResource(R.string.action_previous), 88) { vm.playerConnection.skipPrevious() }
                BigRoundButton(
                    icon = if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    label = stringResource(if (player.isPlaying) R.string.action_pause else R.string.action_play),
                    sizeDp = 112,
                    primary = true
                ) { vm.playerConnection.playPause() }
                BigRoundButton(Icons.Rounded.SkipNext, stringResource(R.string.action_next), 88) { vm.playerConnection.skipNext() }
            }
        }
    }
}

@Composable
private fun BigRoundButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    sizeDp: Int,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(if (primary) scheme.primary else scheme.surfaceVariant)
                .clickable(onClick = onClick)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (primary) scheme.onPrimary else scheme.onSurface,
                modifier = Modifier.size((sizeDp * 0.5f).dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (primary) scheme.primary else scheme.onSurfaceVariant)
    }
}

@Suppress("unused")
private val transparentForLayout: Color = Color.Transparent
