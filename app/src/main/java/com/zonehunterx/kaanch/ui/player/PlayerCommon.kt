package com.zonehunterx.kaanch.ui.player

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.playback.PlayerConnection
import com.zonehunterx.kaanch.playback.PlayerUiState
import com.zonehunterx.kaanch.playback.cycleShuffle

/** Shuffle cycles off -> track shuffle -> album shuffle. */
@Composable
fun ShuffleButton(connection: PlayerConnection, player: PlayerUiState, modifier: Modifier = Modifier) {
    val active = player.shuffleEnabled
    IconButton(onClick = { connection.cycleShuffle() }, modifier = modifier) {
        Icon(
            imageVector = Icons.Rounded.Shuffle,
            contentDescription = stringResource(if (active) R.string.action_shuffle_on else R.string.action_shuffle_off),
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(26.dp)
        )
    }
}

/** Repeat cycles off -> all -> one. */
@Composable
fun RepeatButton(connection: PlayerConnection, player: PlayerUiState, modifier: Modifier = Modifier) {
    val mode = player.repeatMode
    val active = mode != Player.REPEAT_MODE_OFF
    IconButton(onClick = { connection.cycleRepeat() }, modifier = modifier) {
        Icon(
            imageVector = if (mode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            contentDescription = stringResource(
                when (mode) {
                    Player.REPEAT_MODE_ALL -> R.string.action_repeat_all
                    Player.REPEAT_MODE_ONE -> R.string.action_repeat_one
                    else -> R.string.action_repeat_off
                }
            ),
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(26.dp)
        )
    }
}

/** Maps the raw ExoPlayer error name to a short, friendly message resource. */
fun playbackErrorRes(raw: String?): Int? {
    if (raw.isNullOrBlank()) return null
    return when {
        raw.contains("FILE_NOT_FOUND", ignoreCase = true) -> R.string.error_file_missing
        raw.contains("IO", ignoreCase = true) || raw.contains("NETWORK", ignoreCase = true) -> R.string.error_file_unreadable
        raw.contains("DECOD", ignoreCase = true) || raw.contains("PARSING", ignoreCase = true) -> R.string.error_file_unsupported
        else -> R.string.error_playback
    }
}
