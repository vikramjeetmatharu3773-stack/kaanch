package com.zonehunterx.kaanch.ui.theme

import android.app.WallpaperManager
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.zonehunterx.kaanch.core.CrashLog
import com.zonehunterx.kaanch.data.prefs.Settings

val LocalSettings = staticCompositionLocalOf { Settings() }
val LocalGlassBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Background gradient behind every screen; the same backdrop feeds the liquid glass surfaces. */
@Composable
fun rememberBackdropBrush(accent: Color, dark: Boolean, amoled: Boolean): Brush = remember(accent, dark, amoled) {
    val base = when {
        amoled -> MusicColors.AmoledBase
        dark -> MusicColors.BaseDark
        else -> MusicColors.BaseLight
    }
    val glow = if (dark) 0.22f else 0.30f
    Brush.linearGradient(
        listOf(
            base,
            lerp(base, accent, glow),
            lerp(base, MusicColors.Rani, glow * 0.6f),
            lerp(base, MusicColors.Teal, glow * 0.7f),
            base
        )
    )
}

/** Builds the Material colour scheme from theme settings, optional artwork and wallpaper colours. */
@Composable
fun rememberColorScheme(settings: Settings, artwork: ArtworkPalette?, dark: Boolean, amoled: Boolean): ColorScheme {
    val context = LocalContext.current
    val mode = settings.str("theme.mode")
    val source = settings.str("theme.colorSource")
    val custom = parseHexColor(settings.str("theme.accent"))
    val wallpaper = remember(source, dark) {
        if (source != "wallpaper") null else {
            val wc = runCatching {
                val wm = WallpaperManager.getInstance(context)
                wm.getWallpaperColors(if (dark) WallpaperManager.FLAG_SYSTEM else WallpaperManager.FLAG_SYSTEM)
            }.onFailure { CrashLog.log("Theme", "Wallpaper colour unavailable", it) }.getOrNull()
            val colorInt = wc?.primaryColor ?: wc?.secondaryColor
            colorInt?.let { intColor ->
                Color(
                    red = ((intColor shr 16) and 0xFF).toFloat() / 255f,
                    green = ((intColor shr 8) and 0xFF).toFloat() / 255f,
                    blue = (intColor and 0xFF).toFloat() / 255f,
                    alpha = ((intColor ushr 24) and 0xFF).toFloat() / 255f
                )
            }
        }
    }
    val accent = when (source) {
        "artwork" -> artwork?.vibrant ?: artwork?.dominant ?: MusicColors.Marigold
        "wallpaper" -> wallpaper ?: custom ?: MusicColors.Marigold
        "custom" -> custom ?: MusicColors.Marigold
        else -> MusicColors.Marigold
    }
    val base = when {
        amoled -> MusicColors.AmoledBase
        dark -> MusicColors.BaseDark
        else -> MusicColors.BaseLight
    }
    val raised = when {
        amoled -> Color(0xFF0E1120)
        dark -> MusicColors.RaisedDark
        else -> MusicColors.RaisedLight
    }
    val onBase = if (dark) MusicColors.OnDark else MusicColors.OnLight
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF171C33) else Color.White
    if (dark) {
        return darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = lerp(raised, accent, 0.32f),
            onPrimaryContainer = MusicColors.OnDark,
            secondary = MusicColors.Rani,
            onSecondary = Color(0xFF2A0A14),
            secondaryContainer = lerp(raised, MusicColors.Rani, 0.28f),
            onSecondaryContainer = MusicColors.OnDark,
            tertiary = MusicColors.Teal,
            onTertiary = Color(0xFF08201C),
            tertiaryContainer = lerp(raised, MusicColors.Teal, 0.28f),
            onTertiaryContainer = MusicColors.OnDark,
            background = base,
            onBackground = onBase,
            surface = raised,
            onSurface = onBase,
            surfaceVariant = lerp(raised, onBase, 0.08f),
            onSurfaceVariant = onBase.copy(alpha = 0.78f),
            outline = onBase.copy(alpha = 0.28f),
            outlineVariant = onBase.copy(alpha = 0.14f),
            error = MusicColors.Danger,
            onError = Color(0xFF2B0000)
        )
    }
    val primaryLight = if (source == "custom" || source == "wallpaper" || source == "artwork") {
        if (accent.luminance() > 0.72f) lerp(accent, Color(0xFF171C33), 0.35f) else accent
    } else MusicColors.MarigoldLight
    return lightColorScheme(
        primary = primaryLight,
        onPrimary = if (primaryLight.luminance() > 0.45f) Color(0xFF171C33) else Color.White,
        primaryContainer = lerp(Color.White, primaryLight, 0.18f),
        onPrimaryContainer = MusicColors.OnLight,
        secondary = MusicColors.RaniLight,
        onSecondary = Color.White,
        secondaryContainer = lerp(Color.White, MusicColors.RaniLight, 0.16f),
        onSecondaryContainer = MusicColors.OnLight,
        tertiary = MusicColors.TealLight,
        onTertiary = Color.White,
        tertiaryContainer = lerp(Color.White, MusicColors.TealLight, 0.16f),
        onTertiaryContainer = MusicColors.OnLight,
        background = base,
        onBackground = onBase,
        surface = raised,
        onSurface = onBase,
        surfaceVariant = lerp(raised, onBase, 0.06f),
        onSurfaceVariant = onBase.copy(alpha = 0.76f),
        outline = onBase.copy(alpha = 0.3f),
        outlineVariant = onBase.copy(alpha = 0.14f),
        error = Color(0xFFB3261E),
        onError = Color.White
    )
}

/** Applies colours, type, shapes, settings, the glass backdrop and edge-to-edge content colours. */
@Composable
fun MusicTheme(settings: Settings, artwork: ArtworkPalette?, content: @Composable () -> Unit) {
    val mode = settings.str("theme.mode")
    val dark = when (mode) {
        "light" -> false
        "dark", "amoled" -> true
        else -> isSystemInDarkTheme()
    }
    val amoled = mode == "amoled"
    val scheme = rememberColorScheme(settings, artwork, dark, amoled)
    val brush = rememberBackdropBrush(scheme.primary, dark, amoled)
    val backdrop = rememberCanvasBackdrop(onDraw = { drawRect(brush) })
    val typography = remember(settings.float("theme.textScale")) { musicTypography(settings.float("theme.textScale")) }
    val shapes = remember(settings.float("theme.corner")) { musicShapes(settings.float("theme.corner")) }
    CompositionLocalProvider(LocalSettings provides settings, LocalGlassBackdrop provides backdrop) {
        MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes) {
            CompositionLocalProvider(LocalContentColor provides scheme.onBackground) {
                Box(modifier = Modifier.fillMaxSize().background(brush)) {
                    content()
                }
            }
        }
    }
}
