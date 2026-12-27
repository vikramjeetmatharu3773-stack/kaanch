package com.zonehunterx.kaanch.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.defaultWeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import com.zonehunterx.kaanch.R

/** 2x2 widget: large artwork, title/artist and previous / play-pause / next controls. */
class SquareWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadWidgetSnapshot(context, artSizePx = 220)
        provideContent { SquareWidgetContent(snapshot) }
    }
}

class SquareWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SquareWidget()
}

@Composable
private fun SquareWidgetContent(snapshot: WidgetSnapshot) {
    WidgetSurface(snapshot = snapshot, cornerDp = 24) {
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (snapshot.hasSong) {
                Box(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    contentAlignment = Alignment.Center
                ) {
                    WidgetArtwork(snapshot = snapshot, sizeDp = 112)
                }
                Spacer(GlanceModifier.size(6.dp))
                WidgetTitle(text = snapshot.title, sizeSp = 15, maxLines = 1)
                WidgetSubtitle(
                    text = snapshot.artist.ifBlank { stringResource(R.string.unknown_artist) },
                    sizeSp = 12,
                    modifier = GlanceModifier.padding(top = 1.dp)
                )
                Spacer(GlanceModifier.size(6.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WidgetIconButton(
                        iconRes = R.drawable.ic_widget_prev,
                        description = stringResource(R.string.widget_previous),
                        sizeDp = 34,
                        action = actionRunCallback<WidgetPrevious>()
                    )
                    Spacer(GlanceModifier.width(10.dp))
                    WidgetIconButton(
                        iconRes = if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                        description = stringResource(if (snapshot.isPlaying) R.string.widget_pause else R.string.widget_play),
                        sizeDp = 42,
                        action = actionRunCallback<WidgetToggle>(),
                        tintBackground = WidgetColors.accent
                    )
                    Spacer(GlanceModifier.width(10.dp))
                    WidgetIconButton(
                        iconRes = R.drawable.ic_widget_next,
                        description = stringResource(R.string.widget_next),
                        sizeDp = 34,
                        action = actionRunCallback<WidgetNext>()
                    )
                }
            } else {
                Box(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    contentAlignment = Alignment.Center
                ) {
                    WidgetArtwork(snapshot = snapshot, sizeDp = 112)
                }
                Spacer(GlanceModifier.size(6.dp))
                WidgetTitle(text = stringResource(R.string.widget_nothing_playing), sizeSp = 15)
                WidgetSubtitle(
                    text = stringResource(R.string.widget_tap_to_open),
                    sizeSp = 12,
                    modifier = GlanceModifier.padding(top = 1.dp)
                )
            }
        }
    }
}
