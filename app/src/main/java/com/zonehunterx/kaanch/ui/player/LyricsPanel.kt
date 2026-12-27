package com.zonehunterx.kaanch.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.data.db.BookmarkEntity
import com.zonehunterx.kaanch.data.db.SongEntity
import com.zonehunterx.kaanch.data.repo.LyricsResult
import com.zonehunterx.kaanch.playback.AbRepeatLogic
import com.zonehunterx.kaanch.playback.AbRepeatState
import com.zonehunterx.kaanch.playback.Bookmarks
import com.zonehunterx.kaanch.playback.SleepMode
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.Artwork
import com.zonehunterx.kaanch.ui.component.ConfirmDialog
import com.zonehunterx.kaanch.ui.component.ReorderableColumn
import com.zonehunterx.kaanch.ui.component.TextInputDialog
import com.zonehunterx.kaanch.ui.component.formatTime
import com.zonehunterx.kaanch.ui.setLyricsOffset
import kotlinx.coroutines.launch

/** Synced or plain lyrics with tap-to-seek and an offset control. */
@Composable
fun LyricsPanel(vm: MusicViewModel, song: SongEntity, modifier: Modifier = Modifier) {
    val player by vm.player.collectAsStateWithLifecycle()
    val users by vm.userMap.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var result by remember(song.key) { mutableStateOf<LyricsResult?>(null) }
    LaunchedEffect(song.key) { result = vm.lyricsRepo.load(song) }
    val offsetMs = users[song.key]?.lyricsOffsetMs ?: 0L
    val doc = result?.document
    val textSize = settings.float("lyrics.textSize").coerceIn(12f, 40f)
    val centered = settings.str("lyrics.align") != "left"
    val align = if (centered) TextAlign.Center else TextAlign.Start
    val listState = rememberLazyListState()
    val position = (player.positionMs + offsetMs).coerceAtLeast(0L)
    val currentIndex = if (doc?.synced == true) doc.lines.indexOfLast { it.timeMs <= position } else -1
    LaunchedEffect(currentIndex) {
        if (currentIndex >= 0 && doc?.synced == true) {
            listState.animateScrollToItem((currentIndex - 1).coerceAtLeast(0))
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        when {
            result == null -> Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            doc == null || doc.plainText.isBlank() -> Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(R.string.lyrics_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            doc.synced -> {
                LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 380.dp)) {
                    itemsIndexed(doc.lines, key = { i, line -> "$i-${line.timeMs}" }) { index, line ->
                        val active = index == currentIndex
                        val passed = index < currentIndex
                        Text(
                            text = line.text.ifBlank { "♪" },
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = (textSize * (if (active) 1.12f else 1f)).sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = when {
                                active -> MaterialTheme.colorScheme.primary
                                passed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            },
                            textAlign = align,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.playerConnection.seekTo((line.timeMs - offsetMs).coerceAtLeast(0L)) }
                                .padding(vertical = 6.dp, horizontal = 12.dp)
                        )
                    }
                }
            }
            else -> Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
            ) {
                doc.plainText.split('\n').forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = textSize.sp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                        textAlign = align,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                    )
                }
            }
        }
        if (doc != null && doc.plainText.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            ) {
                TextButton(onClick = { vm.setLyricsOffset(song.key, (offsetMs - 500L).coerceAtLeast(-600_000L)) }) {
                    Text(stringResource(R.string.lyrics_offset_minus))
                }
                Text(
                    text = stringResource(R.string.lyrics_offset_value, offsetMs / 1000f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { vm.setLyricsOffset(song.key, (offsetMs + 500L).coerceAtMost(600_000L)) }) {
                    Text(stringResource(R.string.lyrics_offset_plus))
                }
            }
            if (!doc.synced) {
                Text(
                    stringResource(R.string.lyrics_plain_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                )
            }
            val sourceKey = when (result?.source) {
                "sidecar" -> R.string.lyrics_source_sidecar
                "embedded" -> R.string.lyrics_source_embedded
                else -> R.string.lyrics_source_none
            }
            if (result?.source != "none") {
                Text(
                    stringResource(sourceKey),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                )
            }
        }
    }
}
