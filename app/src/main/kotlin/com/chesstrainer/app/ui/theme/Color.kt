package com.chesstrainer.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * Material 3 colour schemes: charcoal neutrals, one jade accent for actions and gold (tertiary)
 * for highlights such as wins and brilliant moves. Original to this app.
 * Screens use MaterialTheme.colorScheme roles only; chess-specific colours live in ChessColors.
 */

internal val LightScheme = lightColorScheme(
    primary = Color(0xFF146C4B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA6F2C9),
    onPrimaryContainer = Color(0xFF002114),
    secondary = Color(0xFF4C6356),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCEE9D8),
    onSecondaryContainer = Color(0xFF092016),
    tertiary = Color(0xFF7A5900),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDF9E),
    onTertiaryContainer = Color(0xFF261A00),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF6F8F6),
    onBackground = Color(0xFF171D1A),
    surface = Color(0xFFF6F8F6),
    onSurface = Color(0xFF171D1A),
    surfaceVariant = Color(0xFFDCE5DE),
    onSurfaceVariant = Color(0xFF404943),
    outline = Color(0xFF707973),
    outlineVariant = Color(0xFFC0C9C2),
    inverseSurface = Color(0xFF2C322F),
    inverseOnSurface = Color(0xFFEDF2EE),
    inversePrimary = Color(0xFF8AD5AE),
    surfaceDim = Color(0xFFD6DBD8),
    surfaceBright = Color(0xFFF6F8F6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F3F1),
    surfaceContainer = Color(0xFFEAEEEB),
    surfaceContainerHigh = Color(0xFFE4E9E6),
    surfaceContainerHighest = Color(0xFFDEE3E0),
)

internal val DarkScheme = darkColorScheme(
    primary = Color(0xFF5ED6A0),
    onPrimary = Color(0xFF003822),
    primaryContainer = Color(0xFF134D35),
    onPrimaryContainer = Color(0xFFB8F2D4),
    secondary = Color(0xFFB5CCBF),
    onSecondary = Color(0xFF20352A),
    secondaryContainer = Color(0xFF2A3A33),
    onSecondaryContainer = Color(0xFFD1E8DB),
    tertiary = Color(0xFFF0C35A),
    onTertiary = Color(0xFF3F2E00),
    tertiaryContainer = Color(0xFF5B4300),
    onTertiaryContainer = Color(0xFFFFDF9E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0F1213),
    onBackground = Color(0xFFE3E6E4),
    surface = Color(0xFF0F1213),
    onSurface = Color(0xFFE3E6E4),
    surfaceVariant = Color(0xFF3C4541),
    onSurfaceVariant = Color(0xFFB9C3BE),
    outline = Color(0xFF85908B),
    outlineVariant = Color(0xFF2E3632),
    inverseSurface = Color(0xFFE3E6E4),
    inverseOnSurface = Color(0xFF2C3132),
    inversePrimary = Color(0xFF1D6B4B),
    surfaceDim = Color(0xFF0F1213),
    surfaceBright = Color(0xFF333B3C),
    surfaceContainerLowest = Color(0xFF0A0C0D),
    surfaceContainerLow = Color(0xFF161A1B),
    surfaceContainer = Color(0xFF1B2021),
    surfaceContainerHigh = Color(0xFF232A2B),
    surfaceContainerHighest = Color(0xFF2C3435),
)

/** Chess colours that mean the same in light and dark themes. */
object ChessColors {
    val Win = Color(0xFF6CC24A)
    val Loss = Color(0xFFE2504A)
    val Draw = Color(0xFF8E979F)

    /** Engine's best move in the position on screen; blue, so it never looks like the green "best was" arrow. */
    val BestNow = Color(0xFF5AA9E6)
}
