package com.zonehunterx.kaanch.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Artwork corners are 16dp, cards use the theme corner, dock and mini player are fully round. */
fun musicShapes(cornerDp: Float = 24f): Shapes {
    val corner = cornerDp.coerceIn(0f, 32f)
    return Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(corner.dp),
        extraLarge = RoundedCornerShape((corner + 8f).coerceAtMost(40f).dp)
    )
}
