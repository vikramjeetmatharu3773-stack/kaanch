package com.zonehunterx.kaanch.ui.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DriveEta
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ActionTile
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import com.zonehunterx.kaanch.ui.component.TextInputDialog
import com.zonehunterx.kaanch.ui.createPlaylist
import com.zonehunterx.kaanch.ui.createSmartPlaylist
import com.zonehunterx.kaanch.ui.importM3u

/** Library hub: collections, browse groups, playlists, tags, M3U import and tools. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    vm: MusicViewModel,
    onOpenCollection: (String) -> Unit,
    onOpenBrowse: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenSmartEditor: (Long) -> Unit,
    onOpenTag: (Long) -> Unit,
    onOpenRoute: (String) -> Unit
) {
    val context = LocalContext.current
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val tags by vm.tags.collectAsStateWithLifecycle()
    var newPlaylist by remember { mutableStateOf(false) }
    var newSmart by remember { mutableStateOf(false) }
    val m3uPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importM3u(uri)
    }
    val collections = listOf(
        "favorites" to R.string.collection_favorites,
        "recently_added" to R.string.collection_recently_added,
        "recently_played" to R.string.collection_recently_played,
        "most_played" to R.string.collection_most_played,
        "never_played" to R.string.collection_never_played
    )
    val browse = listOf(
        Triple("album", R.string.browse_albums, Icons.Rounded.Album),
        Triple("artist", R.string.browse_artists, Icons.Rounded.Person),
        Triple("albumArtist", R.string.browse_album_artists, Icons.Rounded.LibraryMusic),
        Triple("genre", R.string.browse_genres, Icons.Rounded.Audiotrack),
        Triple("composer", R.string.browse_composers, Icons.Rounded.Piano),
        Triple("year", R.string.browse_years, Icons.Rounded.Event),
        Triple("folder", R.string.browse_folders, Icons.Rounded.Folder)
    )

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.tab_library),
            actions = {
                IconButton(onClick = {
                    m3uPicker.launch(arrayOf("audio/x-mpegurl", "audio/mpegurl", "application/vnd.apple.mpegurl", "application/octet-stream", "text/plain"))
                }) { Icon(Icons.Rounded.PlaylistAdd, contentDescription = stringResource(R.string.action_import_m3u)) }
            }
        )
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 130.dp)) {
            item(key = "collections_title") { SectionTitle(stringResource(R.string.library_collections)) }
            item(key = "collections") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    collections.forEach { (id, label) ->
                        AssistChip(onClick = { onOpenCollection(id) }, label = { Text(stringResource(label)) })
                    }
                }
            }
            item(key = "browse_title") { SectionTitle(stringResource(R.string.library_browse)) }
            item(key = "browse") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    browse.forEach { (field, label, icon) ->
                        AssistChip(
                            onClick = { onOpenBrowse(field) },
                            label = { Text(stringResource(label)) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }
            }
            item(key = "playlists_title") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    SectionTitle(stringResource(R.string.library_playlists), modifier = Modifier.weight(1f))
                    TextButton(onClick = { newPlaylist = true }) { Text(stringResource(R.string.new_playlist)) }
                    TextButton(onClick = { newSmart = true }) { Text(stringResource(R.string.new_smart_playlist)) }
                }
            }
            if (playlists.isEmpty()) {
                item(key = "playlists_empty") {
                    Text(
                        stringResource(R.string.playlists_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
            }
            items(playlists, key = { "playlist_${it.id}" }) { playlist ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { onOpenPlaylist(playlist.id) }.padding(vertical = 10.dp)
                ) {
                    Icon(
                        if (playlist.smartRulesJson != null) Icons.Rounded.SmartToy else Icons.Rounded.PlaylistPlay,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(playlist.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            stringResource(if (playlist.smartRulesJson != null) R.string.label_smart_playlist else R.string.label_playlist),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item(key = "tags_title") { SectionTitle(stringResource(R.string.library_tags)) }
            item(key = "tags") {
                if (tags.isEmpty()) {
                    Text(
                        stringResource(R.string.tags_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tags.forEach { tag ->
                            AssistChip(
                                onClick = { onOpenTag(tag.id) },
                                label = { Text("#${tag.name}") },
                                leadingIcon = { Icon(Icons.Rounded.Tag, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
            item(key = "tools_title") { SectionTitle(stringResource(R.string.library_tools)) }
            item(key = "tools") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActionTile(stringResource(R.string.tool_duplicates), { onOpenRoute("duplicates") }, icon = Icons.Rounded.ContentCut, subtitle = stringResource(R.string.tool_duplicates_desc))
                    ActionTile(stringResource(R.string.tool_health), { onOpenRoute("health") }, icon = Icons.Rounded.HealthAndSafety, subtitle = stringResource(R.string.tool_health_desc))
                    ActionTile(stringResource(R.string.tool_stats), { onOpenRoute("stats") }, icon = Icons.Rounded.Insights, subtitle = stringResource(R.string.tool_stats_desc))
                    ActionTile(stringResource(R.string.tool_recap), { onOpenRoute("recap") }, icon = Icons.Rounded.Insights, subtitle = stringResource(R.string.tool_recap_desc))
                    ActionTile(stringResource(R.string.tool_tag_editor), { onOpenRoute("tag_editor") }, icon = Icons.Rounded.Edit, subtitle = stringResource(R.string.tool_tag_editor_desc))
                    ActionTile(stringResource(R.string.tool_driving), { onOpenRoute("driving") }, icon = Icons.Rounded.DriveEta, subtitle = stringResource(R.string.tool_driving_desc))
                    ActionTile(stringResource(R.string.tool_eq), { onOpenRoute("eq") }, icon = Icons.Rounded.GraphicEq, subtitle = stringResource(R.string.tool_eq_desc))
                }
            }
        }
    }

    if (newPlaylist) {
        TextInputDialog(
            title = stringResource(R.string.new_playlist),
            label = stringResource(R.string.playlist_name),
            initial = vm.playlistsRepo.suggestPlaylistName(context.getString(R.string.new_playlist)),
            confirmLabel = stringResource(R.string.action_create),
            onConfirm = { name -> vm.createPlaylist(name) { id -> onOpenPlaylist(id) } },
            onDismiss = { newPlaylist = false }
        )
    }
    if (newSmart) {
        TextInputDialog(
            title = stringResource(R.string.new_smart_playlist),
            label = stringResource(R.string.playlist_name),
            initial = vm.playlistsRepo.suggestPlaylistName(context.getString(R.string.label_smart_playlist)),
            confirmLabel = stringResource(R.string.action_create),
            onConfirm = { name -> vm.createSmartPlaylist(name) { id -> onOpenSmartEditor(id) } },
            onDismiss = { newSmart = false }
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier.padding(top = 16.dp, bottom = 8.dp)
    )
}
