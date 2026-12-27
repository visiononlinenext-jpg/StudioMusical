package com.studiomusical.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF0E0B16)
val SurfaceDark = Color(0xFF181326)
val SurfaceElevated = Color(0xFF231C38)
val AccentPink = Color(0xFFFF4D8D)
val AccentViolet = Color(0xFF8B5CF6)
val AccentCyan = Color(0xFF22D3EE)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val RecordRed = Color(0xFFEF4444)

private val StudioDarkColorScheme = darkColorScheme(
    primary = AccentViolet,
    secondary = AccentPink,
    tertiary = AccentCyan,
    background = BgDark,
    surface = SurfaceDark,
    surfaceVariant = SurfaceElevated,
    onPrimary = TextPrimary,
    onSecondary = TextPrimary,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary
)

@Composable
fun StudioMusicalTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        content = content
    )
}
