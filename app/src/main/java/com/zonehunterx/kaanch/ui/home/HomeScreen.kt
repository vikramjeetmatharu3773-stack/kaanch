package com.zonehunterx.kaanch.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.cancelScan
import com.zonehunterx.kaanch.ui.component.ArtCard
import com.zonehunterx.kaanch.ui.component.EmptyState
import com.zonehunterx.kaanch.ui.component.SongRow
import com.zonehunterx.kaanch.ui.onSongLongPress
import com.zonehunterx.kaanch.ui.onSongTap
import com.zonehunterx.kaanch.ui.scanNow

/** Home: greeting, search/settings, chips, album carousel, playlists and recently added. */
@Composable
fun HomeScreen(
    vm: MusicViewModel,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSongs: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenGroup: (String, String) -> Unit,
    onOpenTag: (Long) -> Unit
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val songs by vm.songs.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val users by vm.userMap.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val tags by vm.tags.collectAsStateWithLifecycle()
    val sections = remember(settings.str("home.sections")) { settings.list("home.sections") }
    val showGreeting = settings.bool("home.greeting")
    val selection = vm.selectedKeys.collectAsStateWithLifecycle().value

    val greeting = remember {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        when {
            hour in 5..11 -> R.string.greeting_morning
            hour in 12..16 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        }
    }
    val albums = remember(songs) {
        songs.filter { it.album.isNotBlank() }.groupBy { it.album.lowercase() }.values
            .map { group -> group.maxByOrNull { it.dateAdded } ?: group.first() }
            .sortedByDescending { it.dateAdded }.take(10)
    }
    val recent = remember(songs) { songs.sortedByDescending { it.dateAdded }.take(8) }
    val genres = remember(songs) {
        songs.map { it.genre.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }.take(8)
    }

    if (songs.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            EmptyState(
                title = stringResource(R.string.empty_library),
                message = stringResource(R.string.empty_library_hint),
                actionLabel = stringResource(R.string.action_scan_now),
                onAction = { vm.scanNow() },
                secondaryLabel = if (vm.scanState.value.running) stringResource(R.string.scan_running) else null,
                onSecondary = { vm.cancelScan() }
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp)
    ) {
        item(key = "header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(if (showGreeting) greeting else R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = stringResource(R.string.home_subtitle, songs.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.action_search))
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.action_settings))
                }
            }
        }
        if ("chips" in sections && (genres.isNotEmpty() || tags.isNotEmpty())) {
            item(key = "chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "chip_all") {
                        AssistChip(onClick = onOpenSongs, label = { Text(stringResource(R.string.home_chip_all)) })
                    }
                    items(genres, key = { "genre_${it.lowercase()}" }) { genre ->
                        AssistChip(onClick = { onOpenGroup("genre", genre) }, label = { Text(genre) })
                    }
                    items(tags, key = { "tag_${it.id}" }) { tag ->
                        AssistChip(onClick = { onOpenTag(tag.id) }, label = { Text("#${tag.name}") })
                    }
                }
            }
        }
        if ("carousel" in sections && albums.isNotEmpty()) {
            item(key = "carousel_title") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp)) {
                    Text(stringResource(R.string.home_pick_up), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onOpenGroup("album", albums.first().album) }) { Text(stringResource(R.string.action_play)) }
                }
            }
            item(key = "carousel") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(albums, key = { "album_${it.album.lowercase()}" }) { song ->
                        ArtCard(
                            title = song.album,
                            subtitle = song.albumArtist.ifBlank { song.artist },
                            artSong = song,
                            width = 150.dp,
                            onClick = { onOpenGroup("album", song.album) }
                        )
                    }
                }
            }
        }
        if ("playlists" in sections) {
            item(key = "playlists_title") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp)) {
                    Text(stringResource(R.string.home_your_playlists), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = onOpenLibrary) { Text(stringResource(R.string.action_see_all)) }
                }
            }
            if (playlists.isEmpty()) {
                item(key = "playlists_empty") {
                    Text(
                        stringResource(R.string.home_playlists_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            } else {
                item(key = "playlists") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(playlists, key = { "playlist_${it.id}" }) { playlist ->
                            ArtCard(
                                title = playlist.name,
                                subtitle = if (playlist.smartRulesJson != null) stringResource(R.string.label_smart_playlist) else stringResource(R.string.label_playlist),
                                artSong = songs.firstOrNull(),
                                coverUri = playlist.coverUri,
                                isSmart = playlist.smartRulesJson != null,
                                width = 128.dp,
                                onClick = { onOpenPlaylist(playlist.id) }
                            )
                        }
                    }
                }
            }
        }
        if ("recent" in sections) {
            item(key = "recent_title") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp)) {
                    Text(stringResource(R.string.home_recently_added), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = onOpenSongs) { Text(stringResource(R.string.action_see_all)) }
                }
            }
            items(recent, key = { "recent_${it.key}" }) { song ->
                SongRow(
                    song = song,
                    isCurrent = song.key == player.currentKey,
                    isPlaying = player.isPlaying,
                    selected = song.key in selection,
                    selectionMode = selection.isNotEmpty(),
                    showArt = true,
                    onTap = { vm.onSongTap(song, recent) },
                    onLongPress = { vm.onSongLongPress(song) }
                )
            }
            item(key = "recent_space") { Spacer(Modifier.height(8.dp)) }
        }
    }
}
