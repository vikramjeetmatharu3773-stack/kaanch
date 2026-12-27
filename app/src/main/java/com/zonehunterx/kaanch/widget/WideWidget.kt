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
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.defaultWeight
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.width
import com.zonehunterx.kaanch.R

/** 4x1 widget: artwork, title/artist and previous / play-pause / next controls in one row. */
class WideWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadWidgetSnapshot(context, artSizePx = 160)
        provideContent { WideWidgetContent(snapshot) }
    }
}

class WideWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WideWidget()
}

@Composable
private fun WideWidgetContent(snapshot: WidgetSnapshot) {
    WidgetSurface(snapshot = snapshot, cornerDp = 24) {
        Row(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetArtwork(snapshot = snapshot, sizeDp = 56)
            Spacer(GlanceModifier.width(10.dp))
            Column(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (snapshot.hasSong) {
                    WidgetTitle(text = snapshot.title, sizeSp = 15)
                    WidgetSubtitle(
                        text = snapshot.artist.ifBlank { stringResource(R.string.unknown_artist) },
                        sizeSp = 12,
                        modifier = GlanceModifier.padding(top = 2.dp)
                    )
                } else {
                    WidgetTitle(text = stringResource(R.string.widget_nothing_playing), sizeSp = 15)
                    WidgetSubtitle(
                        text = stringResource(R.string.widget_tap_to_open),
                        sizeSp = 12,
                        modifier = GlanceModifier.padding(top = 2.dp)
                    )
                }
            }
            if (snapshot.hasSong) {
                Spacer(GlanceModifier.width(6.dp))
                WidgetIconButton(
                    iconRes = R.drawable.ic_widget_prev,
                    description = stringResource(R.string.widget_previous),
                    sizeDp = 34,
                    action = actionRunCallback<WidgetPrevious>()
                )
                Spacer(GlanceModifier.width(6.dp))
                WidgetIconButton(
                    iconRes = if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                    description = stringResource(if (snapshot.isPlaying) R.string.widget_pause else R.string.widget_play),
                    sizeDp = 40,
                    action = actionRunCallback<WidgetToggle>(),
                    tintBackground = WidgetColors.accent
                )
                Spacer(GlanceModifier.width(6.dp))
                WidgetIconButton(
                    iconRes = R.drawable.ic_widget_next,
                    description = stringResource(R.string.widget_next),
                    sizeDp = 34,
                    action = actionRunCallback<WidgetNext>()
                )
            }
        }
    }
}
