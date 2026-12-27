package com.zonehunterx.kaanch.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Type scale from docs/03: screen title 30, section 20, row title 16, row detail 13, minimum 12.
 * Anek font files are not bundled yet, so the system font family is used for every script.
 */
fun musicTypography(textScale: Float = 1f): Typography {
    val scale = textScale.coerceIn(0.85f, 1.4f)
    val family = FontFamily.Default
    fun style(size: Int, weight: FontWeight = FontWeight.Normal): TextStyle =
        TextStyle(fontFamily = family, fontWeight = weight, fontSize = (size * scale).sp, lineHeight = (size * scale * 1.3f).sp)
    return Typography(
        displayLarge = style(30, FontWeight.Bold),
        displayMedium = style(28, FontWeight.Bold),
        displaySmall = style(26, FontWeight.SemiBold),
        headlineLarge = style(30, FontWeight.Bold),
        headlineMedium = style(26, FontWeight.SemiBold),
        headlineSmall = style(22, FontWeight.SemiBold),
        titleLarge = style(20, FontWeight.SemiBold),
        titleMedium = style(16, FontWeight.Medium),
        titleSmall = style(14, FontWeight.Medium),
        bodyLarge = style(16),
        bodyMedium = style(14),
        bodySmall = style(13),
        labelLarge = style(14, FontWeight.Medium),
        labelMedium = style(13, FontWeight.Medium),
        labelSmall = style(12, FontWeight.Medium)
    )
}
