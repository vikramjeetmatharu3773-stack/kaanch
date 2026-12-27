package com.zonehunterx.kaanch.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.Artwork
import com.zonehunterx.kaanch.ui.component.EmptyState
import com.zonehunterx.kaanch.ui.component.ScreenHeader

fun browseTitleRes(field: String): Int = when (field) {
    "album" -> R.string.browse_albums
    "artist" -> R.string.browse_artists
    "albumArtist" -> R.string.browse_album_artists
    "genre" -> R.string.browse_genres
    "composer" -> R.string.browse_composers
    "year" -> R.string.browse_years
    "folder" -> R.string.browse_folders
    else -> R.string.tab_library
}

/** Lists the groups for one browse field (albums, artists, genres, years, folders...). */
@Composable
fun BrowseScreen(vm: MusicViewModel, field: String, onOpenGroup: (String, String) -> Unit) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val groups = remember(songs, field, settings) { SongGroups.grouping(songs, field, settings) }
    val unknown = stringResource(R.string.unknown)
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(browseTitleRes(field)), subtitle = stringResource(R.string.groups_count, groups.size))
        if (groups.isEmpty()) {
            EmptyState(title = stringResource(R.string.empty_library), message = stringResource(R.string.empty_library_hint))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(groups, key = { it.first }) { pair ->
                    val value = pair.first
                    val list = pair.second
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenGroup(field, value) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        Artwork(song = SongGroups.artSong(list), modifier = Modifier.size(52.dp), shape = MaterialTheme.shapes.medium)
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Text(
                                text = SongGroups.label(field, value, unknown),
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.count_songs, list.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
