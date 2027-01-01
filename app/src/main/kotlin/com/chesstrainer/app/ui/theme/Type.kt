package com.chesstrainer.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.chesstrainer.app.R
import kotlinx.coroutines.flow.map

/*
 * Bundled typefaces, both under the SIL Open Font License (see licenses/).
 * Schibsted Grotesk is the app speaking: titles, rows, buttons, numbers.
 * Newsreader is the coach speaking, set like the text of a chess book. Use it for nothing else.
 */

private val WEIGHTS = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

/** Newsreader's optical size; the coach's text is set between 19 and 25 sp. */
private const val COACH_OPTICAL_SIZE = 20f

val AppFont: FontFamily = FontFamily(
    WEIGHTS.map { weight ->
        Font(
            R.font.schibsted_grotesk,
            weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
        )
    },
)

private val CoachFont: FontFamily = FontFamily(
    Font(
        R.font.newsreader,
        FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Normal.weight),
            FontVariation.Setting("opsz", COACH_OPTICAL_SIZE),
        ),
    ),
)

/** Tabular figures so clocks and ratings don't shift as digits change. */
const val TABULAR_NUMBERS = "tnum"

private fun app(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Double = 0.0) = TextStyle(
    fontFamily = AppFont,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.em,
)

private fun coach(size: Int, line: Int) = TextStyle(
    fontFamily = CoachFont,
    fontSize = size.sp,
    lineHeight = line.sp,
    lineBreak = LineBreak.Paragraph,
)

/** How the coach's words are set. */
object CoachType {
    /** One sentence that opens a screen. */
    val headline = coach(25, 32)

    /** Paragraphs under the board. */
    val body = coach(20, 28)
}

internal val AppTypography = Typography(
    displayLarge = app(44, 50, FontWeight.SemiBold, -0.02),
    displayMedium = app(38, 44, FontWeight.SemiBold, -0.02),
    displaySmall = app(34, 40, FontWeight.SemiBold, -0.01),
    headlineLarge = app(30, 36, FontWeight.SemiBold, -0.01),
    headlineMedium = app(26, 32, FontWeight.SemiBold, -0.01),
    headlineSmall = app(22, 28, FontWeight.SemiBold),
    titleLarge = app(20, 26, FontWeight.SemiBold),
    titleMedium = app(18, 24, FontWeight.SemiBold),
    titleSmall = app(16, 21, FontWeight.SemiBold),
    bodyLarge = app(16, 23),
    bodyMedium = app(15, 21),
    bodySmall = app(14, 19),
    labelLarge = app(16, 21, FontWeight.SemiBold),
    labelMedium = app(14, 18, FontWeight.Medium),
    labelSmall = app(13, 17, FontWeight.Medium),
)
