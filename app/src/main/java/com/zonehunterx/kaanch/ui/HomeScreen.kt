package com.zonehunterx.kaanch.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zonehunterx.kaanch.R

@Composable
fun HomeScreen(
    state: UiState,
    hasPermission: Boolean,
    onAllow: () -> Unit,
    onPlay: (Int) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit
) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding().navigationBarsPadding()) {
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(16.dp)
            )
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    !hasPermission -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            stringResource(R.string.permission_text),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                        Button(onClick = onAllow) { Text(stringResource(R.string.allow)) }
                    }
                    state.loading -> CircularProgressIndicator()
                    state.songs.isEmpty() -> Text(stringResource(R.string.empty_library))
                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        itemsIndexed(state.songs, key = { _, song -> song.id }) { index, song ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlay(index) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    song.artist,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
            if (state.title != null) MiniPlayer(state, onToggle, onNext)
        }
    }
}

@Composable
private fun MiniPlayer(state: UiState, onToggle: () -> Unit, onNext: () -> Unit) {
    GlassSurface(Modifier.fillMaxWidth().padding(12.dp)) {
        Row(
            Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(state.title.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    state.artist.orEmpty(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = onToggle) {
                Text(stringResource(if (state.isPlaying) R.string.pause else R.string.play))
            }
            TextButton(onClick = onNext) { Text(stringResource(R.string.next)) }
        }
    }
}
