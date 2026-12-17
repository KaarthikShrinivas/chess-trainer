package com.chesstrainer.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** App palette: dark slate with a teal accent. Original to this app. */
object AppColors {
    val Background = Color(0xFF1E2328)
    val Surface = Color(0xFF272D33)
    val SurfaceRaised = Color(0xFF323941)
    val Accent = Color(0xFF3FB5A3)
    val OnAccent = Color(0xFF0E1A18)
    val TextPrimary = Color(0xFFEDEFF1)
    val TextSecondary = Color(0xFFA7B0B8)

    /** Icons and text of controls that cannot be used right now. */
    val TextDisabled = Color(0x66A7B0B8)
    val Danger = Color(0xFFE0533D)
}

private val DarkScheme = darkColorScheme(
    primary = AppColors.Accent,
    onPrimary = AppColors.OnAccent,
    background = AppColors.Background,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.Surface,
    onSurface = AppColors.TextPrimary,
    surfaceVariant = AppColors.SurfaceRaised,
    onSurfaceVariant = AppColors.TextSecondary,
    error = AppColors.Danger,
)

@Composable
fun ChessTrainerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, content = content)
}
