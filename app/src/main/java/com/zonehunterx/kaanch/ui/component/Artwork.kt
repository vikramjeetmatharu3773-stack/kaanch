package com.zonehunterx.kaanch.ui.component

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.zonehunterx.kaanch.MusicApp
import com.zonehunterx.kaanch.data.db.SongEntity

/** Resolves an artwork model (cached bitmap, cache file or content URI) without blocking the UI. */
@Composable
fun rememberArtworkModel(song: SongEntity?): Any? {
    val context = LocalContext.current
    val loader = remember(context) { (context.applicationContext as? MusicApp)?.container?.artworkLoader }
    var model by remember(song?.key, song?.albumId, song?.uri) { mutableStateOf<Any?>(song?.let { loader?.cachedBitmap(it) }) }
    LaunchedEffect(song?.key, song?.albumId, song?.uri) {
        val current = song
        if (current == null || loader == null) {
            model = null
            return@LaunchedEffect
        }
        model = loader.cachedBitmap(current) ?: runCatching { loader.resolve(current) }.getOrNull()
    }
    return model
}

/** Artwork with a quiet placeholder for missing or very large/broken covers. */
@Composable
fun Artwork(
    song: SongEntity?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    iconTint: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
) {
    val model = rememberArtworkModel(song)
    Box(
        modifier = modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = iconTint, modifier = Modifier.fillMaxSize(0.45f))
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clip(shape),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
fun CoverOrArtwork(coverUri: String?, song: SongEntity?, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(16.dp)) {
    if (!coverUri.isNullOrBlank()) UriArtwork(coverUri, modifier = modifier, shape = shape, fallbackSong = song)
    else Artwork(song, modifier = modifier, shape = shape)
}

/** Artwork for an arbitrary URI (for example a playlist cover picked by the user). */
@Composable
fun UriArtwork(uri: String, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(16.dp), fallbackSong: SongEntity? = null) {
    if (uri.isBlank()) {
        Artwork(fallbackSong, modifier, shape)
        return
    }
    Box(
        modifier = modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f), modifier = Modifier.fillMaxSize(0.45f))
        AsyncImage(
            model = runCatching { Uri.parse(uri) }.getOrNull(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().clip(shape),
            contentScale = ContentScale.Crop
        )
    }
}
