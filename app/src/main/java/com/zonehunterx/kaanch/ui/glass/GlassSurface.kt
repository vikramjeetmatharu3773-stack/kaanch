package com.zonehunterx.kaanch.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.zonehunterx.kaanch.ui.theme.LocalGlassBackdrop
import com.zonehunterx.kaanch.ui.theme.LocalSettings

/**
 * The only glass surface in the app. Liquid (Android 13+ with backdrop), Frosted (Android 12+)
 * and Solid fallbacks are chosen automatically from settings and battery saver state.
 * Screens must never import the backdrop library directly.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tint: Color? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val settings = LocalSettings.current
    val backdrop = LocalGlassBackdrop.current
    val tier = rememberGlassTier()
    val scheme = MaterialTheme.colorScheme
    val surfaceTint = tint ?: scheme.surface
    val tintAlpha = settings.float("glass.tintAlpha").coerceIn(0f, 0.95f)
    val blurDp = settings.float("glass.blur").coerceIn(0f, 40f)
    val refractionDp = settings.float("glass.refraction").coerceIn(0f, 40f)
    val highlight = settings.bool("glass.highlight")
    val border = scheme.onSurface.copy(alpha = if (scheme.background.luminanceCompat() > 0.5f) 0.12f else 0.18f)

    when {
        tier == GlassTier.LIQUID && backdrop != null -> {
            val blurPx = with(androidx.compose.ui.platform.LocalDensity.current) { blurDp.dp.toPx() }
            val refrPx = with(androidx.compose.ui.platform.LocalDensity.current) { refractionDp.dp.toPx() }
            Box(
                modifier = modifier.drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        if (blurPx > 0f) blur(blurPx)
                        if (refrPx > 0f) lens(refrPx * 0.6f, refrPx, depthEffect = true)
                    },
                    highlight = if (highlight) ({ Highlight.Default }) else null,
                    shadow = { Shadow.Default },
                    onDrawSurface = { drawRect(surfaceTint.copy(alpha = tintAlpha)) }
                )
            ) {
                Box(Modifier.padding(contentPadding), content = content)
            }
        }
        tier == GlassTier.FROSTED -> {
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(surfaceTint.copy(alpha = (tintAlpha + 0.46f).coerceAtMost(0.94f)))
                    .border(1.dp, border, shape)
            ) {
                Box(Modifier.padding(contentPadding), content = content)
            }
        }
        else -> {
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(surfaceTint.copy(alpha = 0.97f))
                    .border(1.dp, border, shape)
            ) {
                Box(Modifier.padding(contentPadding), content = content)
            }
        }
    }
}

private fun Color.luminanceCompat(): Float {
    fun channel(v: Float): Float = if (v <= 0.03928f) v / 12.92f else Math.pow(((v + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    return 0.2126f * channel(red) + 0.7152f * channel(green) + 0.0722f * channel(blue)
}
