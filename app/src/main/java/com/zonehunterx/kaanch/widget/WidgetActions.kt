package com.zonehunterx.kaanch.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.glance.color.ColorProvider as dayNightColor
import com.zonehunterx.kaanch.MainActivity
import com.zonehunterx.kaanch.MusicApp
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.playback.PlayerConnection
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Everything a home-screen widget needs to draw one frame. */
data class WidgetSnapshot(
    val key: String? = null,
    val title: String = "",
    val artist: String = "",
    val artwork: Bitmap? = null,
    val isPlaying: Boolean = false
) {
    val hasSong: Boolean get() = key != null
}

/** Widget palette independent of the in-app theme so widgets stay legible on any wallpaper. */
object WidgetColors {
    val background = dayNightColor(Color(0xFF1E2344), Color(0xFF0F1226))
    val artPlaceholder = ColorProvider(Color(0xFF2E3562))
    val primary = ColorProvider(Color(0xFFFFFFFF))
    val secondary = ColorProvider(Color(0xFFC9CCE3))
    val accent = ColorProvider(Color(0xFFF5A524))
    val accentInk = ColorProvider(Color(0xFF1A1206))
    val button = ColorProvider(Color(0x33FFFFFF))
}

object WidgetUpdater {
    suspend fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        runCatching { MiniWidget().updateAll(appContext) }
            .onFailure { CrashLog.log("WidgetUpdater", "mini update", it) }
        runCatching { SquareWidget().updateAll(appContext) }
            .onFailure { CrashLog.log("WidgetUpdater", "square update", it) }
        runCatching { WideWidget().updateAll(appContext) }
            .onFailure { CrashLog.log("WidgetUpdater", "wide update", it) }
    }
}

private fun scaleDown(source: Bitmap, maxPx: Int): Bitmap {
    val largest = maxOf(source.width, source.height)
    if (largest <= maxPx || largest <= 0) return source
    val scale = maxPx.toFloat() / largest.toFloat()
    val width = (source.width * scale).toInt().coerceAtLeast(1)
    val height = (source.height * scale).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, width, height, true)
}

/** Reads the published playback state plus the current song row and a small artwork bitmap. */
suspend fun loadWidgetSnapshot(context: Context, artSizePx: Int = 0): WidgetSnapshot {
    val app = context.applicationContext as? MusicApp ?: return WidgetSnapshot()
    val (key, playing) = WidgetState.read(context)
    if (key == null) return WidgetSnapshot(isPlaying = playing)
    val song = withContext(AppDispatchers.io) {
        runCatching { app.container.libraryRepository.songDao.findByKey(key) }.getOrNull()
    } ?: return WidgetSnapshot(isPlaying = playing)
    val artwork = null
    return WidgetSnapshot(
        key = key,
        title = song.title.ifBlank { song.fileName },
        artist = song.artist,
        artwork = artwork,
        isPlaying = playing
    )
}

/**
 * Runs a playback command through a short-lived MediaController connection, then refreshes
 * widgets. Works even when the app UI process is in the background.
 */
private suspend fun performPlaybackAction(context: Context, block: (PlayerConnection) -> Unit) {
    val app = context.applicationContext as? MusicApp ?: return
    val connection = PlayerConnection(app, app.container.appScope, app.container.settingsStore)
    try {
        connection.connect()
        val ready = withTimeoutOrNull(4000L) { connection.state.first { it.connected } }
        if (ready?.connected == true) {
            block(connection)
            delay(300L)
        }
    } catch (t: Throwable) {
        CrashLog.log("WidgetActions", "Playback action failed", t)
    } finally {
        runCatching { connection.disconnect() }
    }
    runCatching { WidgetUpdater.refreshAll(app) }
}

internal suspend fun togglePlaybackFromSystem(context: Context) = performPlaybackAction(context) { it.playPause() }

/** Play/pause button on all three widgets. */
class WidgetToggle : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: androidx.glance.GlanceId, parameters: androidx.glance.action.ActionParameters) {
        togglePlaybackFromSystem(context)
    }
}

/** Next button on the square and wide widgets. */
class WidgetNext : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: androidx.glance.GlanceId, parameters: androidx.glance.action.ActionParameters) {
        performPlaybackAction(context) { it.skipNext() }
    }
}

/** Previous button on the square and wide widgets. */
class WidgetPrevious : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: androidx.glance.GlanceId, parameters: androidx.glance.action.ActionParameters) {
        performPlaybackAction(context) { it.skipPrevious() }
    }
}

/** Opens MainActivity (optionally with one of the shortcut actions handled by it). */
fun openAppAction(action: String? = null): Action {
    val intent = Intent().apply {
        setClassName("com.zonehunterx.kaanch", MainActivity::class.java.name)
        if (action != null) this.action = action
    }
    return actionStartActivity(intent)
}

/** Round icon button with a vector drawable (white paths). */
@Composable
fun WidgetIconButton(
    iconRes: Int,
    description: String,
    sizeDp: Int,
    action: Action,
    modifier: GlanceModifier = GlanceModifier,
    tintBackground: ColorProvider = WidgetColors.button
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .cornerRadius((sizeDp / 2).dp)
            .background(tintBackground)
            .clickable(action),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = description,
            modifier = GlanceModifier.size((sizeDp * 0.56f).dp)
        )
    }
}

/** Artwork bitmap or a music-note placeholder, rounded on Android 12+. */
@Composable
fun WidgetArtwork(snapshot: WidgetSnapshot, sizeDp: Int) {
    val radius = (sizeDp / 4).dp
    if (snapshot.artwork != null) {
        Image(
            provider = ImageProvider(snapshot.artwork),
            contentDescription = snapshot.title,
            contentScale = ContentScale.Crop,
            modifier = GlanceModifier.size(sizeDp.dp).cornerRadius(radius)
        )
    } else {
        Box(
            modifier = GlanceModifier.size(sizeDp.dp).cornerRadius(radius).background(WidgetColors.artPlaceholder),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_music),
                contentDescription = null,
                modifier = GlanceModifier.size((sizeDp * 0.5f).dp)
            )
        }
    }
}

/** Title line. */
@Composable
fun WidgetTitle(
    text: String,
    modifier: GlanceModifier = GlanceModifier,
    sizeSp: Int = 15,
    color: ColorProvider = WidgetColors.primary,
    maxLines: Int = 1
) {
    Text(
        text = text,
        modifier = modifier,
        style = TextStyle(color = color, fontSize = sizeSp.sp, fontWeight = FontWeight.Bold),
        maxLines = maxLines
    )
}

/** Secondary line (artist or hint). */
@Composable
fun WidgetSubtitle(
    text: String,
    modifier: GlanceModifier = GlanceModifier,
    sizeSp: Int = 12,
    color: ColorProvider = WidgetColors.secondary,
    maxLines: Int = 1
) {
    Text(
        text = text,
        modifier = modifier,
        style = TextStyle(color = color, fontSize = sizeSp.sp, fontWeight = FontWeight.Normal),
        maxLines = maxLines
    )
}

/** Full-bleed root surface that opens the app when tapped. */
@Composable
fun WidgetSurface(
    snapshot: WidgetSnapshot,
    cornerDp: Int,
    content: @Composable () -> Unit
) {
    val target = if (snapshot.hasSong) MainActivity.ACTION_OPEN_NOW_PLAYING else null
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(cornerDp.dp)
            .background(WidgetColors.background)
            .clickable(openAppAction(target))
    ) {
        content()
    }
}
