package com.zonehunterx.kaanch.ui.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zonehunterx.kaanch.data.db.SongEntity

/** A quiet list row: artwork, title, artist, duration, overflow. Selection and playing states tint it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongRow(
    song: SongEntity,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    showArt: Boolean = true,
    showDuration: Boolean = true,
    showFileInfo: Boolean = false,
    onTap: () -> Unit = {},
    onLongPress: () -> Unit = {},
    onMore: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val bg = when {
        selected -> scheme.primary.copy(alpha = 0.18f)
        isCurrent -> scheme.primary.copy(alpha = 0.08f)
        else -> scheme.surface.copy(alpha = 0.55f)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        if (selectionMode) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = if (selected) scheme.primary else scheme.onSurface.copy(alpha = 0.25f)
                )
            }
        } else if (showArt) {
            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Artwork(song, modifier = Modifier.size(48.dp), shape = RoundedCornerShape(10.dp))
                if (isCurrent) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(scheme.background.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title.ifBlank { song.fileName },
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) scheme.primary else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            val detail = buildString {
                append(song.artist.ifBlank { song.albumArtist.ifBlank { song.album } })
                if (song.album.isNotBlank() && song.album != song.title) append(" · ").append(song.album)
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showFileInfo) {
                Text(
                    text = "${song.fileName} · ${song.mime.ifBlank { "audio" }} · ${formatBytes(song.sizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (showDuration && !selectionMode) {
            Text(
                text = formatTime(song.durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant
            )
        }
        if (onMore != null && !selectionMode) {
            IconButton(onClick = onMore, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = scheme.onSurfaceVariant)
            }
        }
    }
}

/** Compact single-line row used by the compact list mode and dense sheets. */
@Composable
fun CompactSongRow(
    song: SongEntity,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onTap: () -> Unit = {},
    onLongPress: () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) scheme.primary.copy(alpha = 0.18f) else scheme.surface.copy(alpha = 0.4f))
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        if (selectionMode) {
            Icon(
                if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = if (selected) scheme.primary else scheme.onSurface.copy(alpha = 0.25f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = song.title.ifBlank { song.fileName },
            style = MaterialTheme.typography.bodyLarge,
            color = if (isCurrent) scheme.primary else scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.3f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(formatTime(song.durationMs), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
    }
}

/** Grid tile used by the 2-5 column grid view. */
@Composable
fun SongGridCell(
    song: SongEntity,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onTap: () -> Unit = {},
    onLongPress: () -> Unit = {}
) {
    @OptIn(ExperimentalFoundationApi::class)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
            .padding(8.dp)
    ) {
        Box {
            Artwork(song, modifier = Modifier.fillMaxWidth().aspectRatio(1f), shape = RoundedCornerShape(12.dp))
            if (isCurrent) {
                Box(
                    modifier = Modifier.matchParentSize().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.background.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            if (selectionMode && selected) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = song.title.ifBlank { song.fileName },
            style = MaterialTheme.typography.titleSmall,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song.artist,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
