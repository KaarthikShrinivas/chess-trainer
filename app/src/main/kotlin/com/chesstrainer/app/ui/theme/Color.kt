package com.chesstrainer.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * Ebony and boxwood: the app uses the two colours of a wooden chess set and nothing else, so the
 * board is the only strong colour on a screen. Screens use MaterialTheme.colorScheme roles only:
 *   primary           main button, selected row
 *   onSurfaceVariant  secondary text
 *   outlineVariant    hairlines between rows
 *   error, tertiary   a bad and a good verdict in text
 */

private val Ebony = Color(0xFF191614)
private val EbonyRaised = Color(0xFF25201D)
private val EbonyLine = Color(0xFF39322D)
private val Boxwood = Color(0xFFEBDDC1)
private val BoxwoodInk = Color(0xFFF2ECE2)
private val BoxwoodMuted = Color(0xFFAEA499)
private val DarkBad = Color(0xFFEC7C63)
private val DarkGood = Color(0xFF9CC3A2)

private val Paper = Color(0xFFF5F5F3)
private val PaperRaised = Color(0xFFE9E8E4)
private val PaperLine = Color(0xFFD7D5CF)
private val EbonyInk = Color(0xFF1F1B18)
private val EbonyMuted = Color(0xFF655F58)
private val EbonyButton = Color(0xFF231E1A)
private val OnEbonyButton = Color(0xFFF8F4EB)
private val LightBad = Color(0xFFAE3A22)
private val LightGood = Color(0xFF35694A)

/** The few colours a theme is made of; every Material role is filled from them. */
private data class Palette(
    val ground: Color,
    val raised: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val action: Color,
    val onAction: Color,
    val bad: Color,
    val good: Color,
)

internal val DarkScheme = darkColorScheme().filledFrom(
    Palette(Ebony, EbonyRaised, EbonyLine, BoxwoodInk, BoxwoodMuted, Boxwood, Color(0xFF1C1815), DarkBad, DarkGood),
)

internal val LightScheme = lightColorScheme().filledFrom(
    Palette(Paper, PaperRaised, PaperLine, EbonyInk, EbonyMuted, EbonyButton, OnEbonyButton, LightBad, LightGood),
)

private fun ColorScheme.filledFrom(p: Palette): ColorScheme = copy(
    primary = p.action,
    onPrimary = p.onAction,
    primaryContainer = p.raised,
    onPrimaryContainer = p.ink,
    inversePrimary = p.onAction,
    secondary = p.muted,
    onSecondary = p.ground,
    secondaryContainer = p.raised,
    onSecondaryContainer = p.ink,
    tertiary = p.good,
    onTertiary = p.ground,
    tertiaryContainer = p.raised,
    onTertiaryContainer = p.good,
    error = p.bad,
    onError = p.ground,
    errorContainer = p.raised,
    onErrorContainer = p.bad,
    background = p.ground,
    onBackground = p.ink,
    surface = p.ground,
    onSurface = p.ink,
    surfaceVariant = p.raised,
    onSurfaceVariant = p.muted,
    surfaceTint = p.ground,
    inverseSurface = p.ink,
    inverseOnSurface = p.ground,
    outline = p.muted,
    outlineVariant = p.line,
    surfaceBright = p.raised,
    surfaceDim = p.ground,
    surfaceContainerLowest = p.ground,
    surfaceContainerLow = p.ground,
    surfaceContainer = p.raised,
    surfaceContainerHigh = p.raised,
    surfaceContainerHighest = p.line,
)

/** Colours drawn on the board itself, the same in light and dark themes. */
object ChessColors {
    /** The move to play: the coach's and the engine's best move. */
    val Good = Color(0xFFE0BC4A)

    /** The move that was a mistake. */
    val Bad = Color(0xFFD9573F)

    /** Engine's best move in the position on screen; blue, so it never looks like the "best was" arrow. */
    val BestNow = Color(0xFF4F93C9)
}
