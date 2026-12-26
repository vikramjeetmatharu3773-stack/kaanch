package com.zonehunterx.kaanch.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Dark = darkColorScheme(
    primary = Color(0xFFF5A524), onPrimary = Color(0xFF141A33),
    secondary = Color(0xFFF06292), tertiary = Color(0xFF4DD0BD),
    background = Color(0xFF141A33), onBackground = Color(0xFFE9EDF7),
    surface = Color(0xFF202848), onSurface = Color(0xFFE9EDF7)
)

private val Light = lightColorScheme(
    primary = Color(0xFF8A5300), onPrimary = Color.White,
    secondary = Color(0xFFB4235A), tertiary = Color(0xFF00695C),
    background = Color(0xFFEEF1F8), onBackground = Color(0xFF171C33),
    surface = Color.White, onSurface = Color(0xFF171C33)
)

@Composable
fun KaanchTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
