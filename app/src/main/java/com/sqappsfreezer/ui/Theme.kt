package com.sqappsfreezer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// SQAppsFreezer sci-fi premium palette (locked in blueprint Round 4)
val DeepSpace = Color(0xFF0A0A0F)
val SurfaceDark = Color(0xFF1A1A24)
val NeonCyan = Color(0xFF00F0FF)
val NeonAqua = Color(0xFF5CEBC8)
val NeonPink = Color(0xFFFF0055)
val NeonGreen = Color(0xFF00FF9D)
val NeonGold = Color(0xFFFFD700)
val NeonRed = Color(0xFFFF3333)
val TextPrimary = Color(0xFFE8F6FF)
val TextMuted = Color(0xFF8A9BB5)

private val DarkScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = DeepSpace,
    secondary = NeonPink,
    tertiary = NeonGreen,
    background = DeepSpace,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF23232F),
    onSurfaceVariant = TextMuted,
    error = NeonRed
)

@Composable
fun SQTheme(content: @Composable () -> Unit) {
    // Dark-only by design (premium sci-fi). isSystemInDarkTheme kept for future light mode.
    @Suppress("UNUSED_EXPRESSION") isSystemInDarkTheme()
    MaterialTheme(colorScheme = DarkScheme, content = content)
}

/** Theme-aware entry point. Both modes are glassy; Classic keeps sci-fi accents. */
@Composable
fun SQTheme(mode: com.sqappsfreezer.theme.ThemeMode, content: @Composable () -> Unit) {
    val scheme = when (mode) {
        com.sqappsfreezer.theme.ThemeMode.GLASSY -> DarkScheme
        com.sqappsfreezer.theme.ThemeMode.CLASSIC -> DarkScheme
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
