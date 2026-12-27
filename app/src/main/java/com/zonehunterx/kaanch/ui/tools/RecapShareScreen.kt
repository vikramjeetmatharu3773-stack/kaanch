package com.zonehunterx.kaanch.ui.tools

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zonehunterx.kaanch.R
import com.zonehunterx.kaanch.core.AppDispatchers
import com.zonehunterx.kaanch.data.repo.StatsSummary
import com.zonehunterx.kaanch.ui.MusicViewModel
import com.zonehunterx.kaanch.ui.component.ScreenHeader
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.Locale

private data class RecapPreview(val year: Int, val bitmap: Bitmap?, val file: File?)

/** Draws a square 1080px offline recap card into cacheDir/exports and returns the PNG file. */
private object RecapRenderer {
    const val SIZE = 1080

    private fun paint(color: Int, size: Float, bold: Boolean = false, alpha: Int = 255): Paint = Paint().apply {
        isAntiAlias = true
        this.color = color
        textSize = size
        this.alpha = alpha
        typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun String.ellipsized(maxWidth: Float, size: Float, bold: Boolean = false): String {
        val tp = TextPaint(paint(android.graphics.Color.WHITE, size, bold))
        return TextUtils.ellipsize(this, tp, maxWidth, TextUtils.TruncateAt.END).toString()
    }

    fun write(context: android.content.Context, year: Int, summary: StatsSummary): File? = runCatching {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, SIZE.toFloat(), SIZE.toFloat(),
                intArrayOf(0xFF141A33.toInt(), 0xFF3A1F52.toInt(), 0xFF0E3B3A.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), bg)
        canvas.drawCircle(920f, 130f, 250f, Paint().apply { color = 0xFFF5A524.toInt(); alpha = 44; isAntiAlias = true })
        canvas.drawCircle(110f, 990f, 300f, Paint().apply { color = 0xFFF06292.toInt(); alpha = 40; isAntiAlias = true })
        canvas.drawCircle(700f, 900f, 140f, Paint().apply { color = 0xFF4DD0BD.toInt(); alpha = 36; isAntiAlias = true })

        canvas.drawText("MUSIC", 90f, 150f, paint(0xFFF5A524.toInt(), 46f, true))
        canvas.drawText(year.toString(), 86f, 330f, paint(android.graphics.Color.WHITE, 168f, true))
        canvas.drawText("Year in review", 92f, 392f, paint(android.graphics.Color.WHITE, 46f, false, 190))

        val plays = String.format(Locale.US, "%,d", summary.yearPlays)
        val minutes = summary.yearListenedMs / 60_000L
        val hours = minutes / 60L
        val mins = minutes % 60L
        canvas.drawText(plays, 92f, 540f, paint(android.graphics.Color.WHITE, 104f, true))
        canvas.drawText("plays this year", 96f, 594f, paint(android.graphics.Color.WHITE, 40f, false, 185))
        canvas.drawText("${hours}h ${mins}m", 92f, 700f, paint(0xFF4DD0BD.toInt(), 76f, true))
        canvas.drawText("listened", 96f, 746f, paint(android.graphics.Color.WHITE, 36f, false, 185))

        val topSong = summary.topSongs.firstOrNull()
        var y = 834f
        if (topSong != null) {
            val (song, count) = topSong
            canvas.drawText("TOP SONG", 92f, y, paint(0xFFF06292.toInt(), 30f, true))
            y += 52f
            canvas.drawText((song.title.ifBlank { song.fileName }).ellipsized(880f, 48f, true), 92f, y, paint(android.graphics.Color.WHITE, 48f, true))
            y += 42f
            canvas.drawText("${song.artist.ifBlank { "Unknown artist" }}  •  $count plays".ellipsized(880f, 32f), 92f, y, paint(android.graphics.Color.WHITE, 32f, false, 185))
        } else {
            canvas.drawText("No plays recorded for $year yet.", 92f, y, paint(android.graphics.Color.WHITE, 38f, false, 185))
        }
        val topArtist = summary.topArtists.firstOrNull()
        if (topArtist != null && y < 930f) {
            canvas.drawText("TOP ARTIST", 92f, 950f, paint(0xFFF5A524.toInt(), 28f, true))
            canvas.drawText(topArtist.artist.ellipsized(880f, 40f, true), 92f, 1000f, paint(android.graphics.Color.WHITE, 40f, true))
        }
        canvas.drawText("Offline • on this phone only", 92f, 1046f, paint(android.graphics.Color.WHITE, 26f, false, 150))
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "recap-$year.png")
        file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        bitmap.recycle()
        file
    }.getOrNull()
}

/** Generates and shares a square year-in-review image, entirely on-device. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecapShareScreen(vm: MusicViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val events by vm.statsRepo.events.collectAsStateWithLifecycle()
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var selectedYear by remember { mutableStateOf(currentYear) }
    val years = remember(events, currentYear) {
        val cal = Calendar.getInstance()
        (events.map { e -> cal.timeInMillis = e.startedAt; cal.get(Calendar.YEAR) } + currentYear).distinct().sortedDescending()
    }
    val summary by produceState<StatsSummary?>(initialValue = null, events, selectedYear) {
        value = withContext(AppDispatchers.default) {
            runCatching { vm.statsRepo.summary(year = selectedYear) }.getOrNull()
        }
    }
    val preview by produceState<RecapPreview?>(initialValue = null, summary, selectedYear) {
        val data = summary
        value = if (data == null) null else withContext(AppDispatchers.io) {
            val file = RecapRenderer.write(context, selectedYear, data)
            val bitmap = file?.let { runCatching { BitmapFactory.decodeFile(it.absolutePath) }.getOrNull() }
            RecapPreview(selectedYear, bitmap, file)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.recap_title), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                years.forEach { year ->
                    FilterChip(
                        selected = selectedYear == year,
                        onClick = { selectedYear = year },
                        label = { Text(year.toString()) }
                    )
                }
            }
            Text(
                text = stringResource(R.string.recap_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp)
            )
            val shown = preview
            val bitmap = shown?.bitmap
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.recap_preview),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp))
                )
            } else {
                Text(
                    text = stringResource(R.string.recap_rendering),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    val file = shown?.file ?: return@Button
                    scope.launch {
                        runCatching {
                            withContext(AppDispatchers.io) {
                                val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.recap_subject, selectedYear))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(send, context.getString(R.string.recap_share))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                )
                            }
                        }.onFailure { vm.notify(R.string.msg_share_unavailable) }
                    }
                },
                enabled = shown?.file != null,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.recap_share)) }
            Text(
                text = stringResource(R.string.recap_privacy),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
