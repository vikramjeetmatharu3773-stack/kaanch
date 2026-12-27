package com.zonehunterx.kaanch.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.data.repo.ArtistStat
import com.zonehunterx.kaanch.data.repo.MonthStat
import com.zonehunterx.kaanch.data.repo.StatsSummary
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ConfirmDialog
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

@Composable
private fun listenedText(ms: Long): String {
    val totalMin = (ms / 60_000L).coerceAtLeast(0L)
    val hours = totalMin / 60L
    val mins = totalMin % 60L
    return if (hours > 0) stringResource(R.string.stats_duration_hm, hours, mins)
    else stringResource(R.string.stats_duration_m, mins)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(vm: MusicViewModel, onBack: () -> Unit) {
    val events by vm.statsRepo.events.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var selectedYear by remember { mutableStateOf(currentYear) }
    var confirmClear by remember { mutableStateOf(false) }

    val years = remember(events, currentYear) {
        val cal = Calendar.getInstance()
        (events.map { e -> cal.timeInMillis = e.startedAt; cal.get(Calendar.YEAR) } + currentYear).distinct().sortedDescending()
    }
    val summary by produceState<StatsSummary?>(initialValue = null, events, selectedYear) {
        value = withContext(AppDispatchers.Default) {
            runCatching { vm.statsRepo.summary(year = selectedYear) }.getOrNull()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.stats_title), onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item(key = "years") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    years.forEach { year ->
                        FilterChip(
                            selected = selectedYear == year,
                            onClick = { selectedYear = year },
                            label = { Text(year.toString()) }
                        )
                    }
                }
            }
            val data = summary
            if (data == null) {
                item(key = "loading") { LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) }
            } else {
                item(key = "overview") {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Text(stringResource(R.string.stats_total_plays, data.totalPlays), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.stats_total_listened, listenedText(data.totalListenedMs)), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = stringResource(R.string.stats_year_line, selectedYear, data.yearPlays, listenedText(data.yearListenedMs)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        if (data.totalPlays == 0) {
                            Text(
                                text = stringResource(R.string.stats_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
                item(key = "months_title") {
                    Text(stringResource(R.string.stats_by_month), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
                }
                val months = data.byMonth.filter { it.year == selectedYear }
                if (months.isEmpty()) {
                    item(key = "months_empty") {
                        Text(stringResource(R.string.stats_no_month_data), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    val maxPlays = months.maxOf { it.plays }.coerceAtLeast(1)
                    items(months) { month -> MonthBar(month, maxPlays) }
                }
                item(key = "songs_title") {
                    Text(stringResource(R.string.stats_top_songs), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 10.dp))
                }
                if (data.topSongs.isEmpty()) {
                    item(key = "songs_empty") {
                        Text(stringResource(R.string.stats_no_song_data), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(data.topSongs) { entry ->
                        val song = entry.first
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(song.title.ifBlank { song.fileName }, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist.ifBlank { stringResource(R.string.unknown_artist) }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(stringResource(R.string.stats_plays_count, entry.second), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                item(key = "artists_title") {
                    Text(stringResource(R.string.stats_top_artists), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 10.dp))
                }
                if (data.topArtists.isEmpty()) {
                    item(key = "artists_empty") {
                        Text(stringResource(R.string.stats_no_artist_data), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    items(data.topArtists) { artist -> ArtistRow(artist) }
                }
                item(key = "clear") {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 24.dp)) {
                        OutlinedButton(onClick = { confirmClear = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.backup_clear_stats))
                        }
                        Text(
                            text = stringResource(R.string.backup_clear_stats_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.backup_clear_stats),
            message = stringResource(R.string.backup_clear_stats_confirm),
            confirmLabel = stringResource(R.string.action_clear),
            onConfirm = {
                confirmClear = false
                scope.launch {
                    runCatching { vm.statsRepo.clear() }
                        .onSuccess { vm.notify(R.string.msg_stats_cleared) }
                        .onFailure { vm.notify(R.string.msg_action_failed) }
                }
            },
            onDismiss = { confirmClear = false }
        )
    }
}

@Composable
private fun MonthBar(month: MonthStat, maxPlays: Int) {
    val fraction = (month.plays.toFloat() / maxPlays.toFloat()).coerceIn(0f, 1f)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(String.format(Locale.US, "%02d", month.month), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(end = 8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Text(
            text = stringResource(R.string.stats_plays_short, month.plays),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun ArtistRow(artist: ArtistStat) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = "${artist.plays}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 10.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(artist.artist, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listenedText(artist.listenedMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
