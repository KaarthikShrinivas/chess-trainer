package com.chesstrainer.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/** Material 3 theme. Light or dark follows the phone's setting. */
@Composable
fun ChessTrainerTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkScheme else LightScheme
    MaterialTheme(colorScheme = colors, typography = Typography(), shapes = AppShapes) {
        // Screens draw straight on the background, so text and icons default to its "on" colour.
        CompositionLocalProvider(LocalContentColor provides colors.onBackground, content = content)
    }
}
