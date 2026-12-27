package com.zonehunterx.kaanch.ui.theme

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette

/** Colours extracted from the playing artwork to tint the theme and glass. */
data class ArtworkPalette(
    val dominant: Color,
    val vibrant: Color,
    val muted: Color
)

object ArtworkColors {
    fun extract(bitmap: Bitmap?): ArtworkPalette? {
        if (bitmap == null || bitmap.isRecycled) return null
        return runCatching {
            val palette = Palette.from(bitmap).generate()
            val dominant = palette.dominantSwatch?.rgb ?: palette.mutedSwatch?.rgb ?: return null
            val vibrant = palette.vibrantSwatch?.rgb ?: palette.lightVibrantSwatch?.rgb ?: dominant
            val muted = palette.mutedSwatch?.rgb ?: palette.darkMutedSwatch?.rgb ?: dominant
            ArtworkPalette(Color(dominant), Color(vibrant), Color(muted))
        }.getOrNull()
    }

    fun accentOf(bitmap: Bitmap?): Color? = extract(bitmap)?.vibrant
}
