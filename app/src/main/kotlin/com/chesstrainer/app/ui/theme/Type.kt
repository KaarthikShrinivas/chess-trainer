package com.chesstrainer.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.chesstrainer.app.R

/*
 * Bundled typefaces, both under the SIL Open Font License (see licenses/):
 * Manrope for headings, numbers and buttons; Inter for body text.
 * Both are variable fonts, so each weight is one axis setting of the same file.
 */

private val WEIGHTS = listOf(
    FontWeight.Normal,
    FontWeight.Medium,
    FontWeight.SemiBold,
    FontWeight.Bold,
    FontWeight.ExtraBold,
)

private fun variableFamily(resource: Int): FontFamily = FontFamily(
    WEIGHTS.map { weight ->
        Font(resource, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    },
)

val DisplayFont: FontFamily = variableFamily(R.font.manrope)
val BodyFont: FontFamily = variableFamily(R.font.inter)

/** Tabular figures so clocks and ratings don't shift as digits change. */
const val TABULAR_NUMBERS = "tnum"

private fun display(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = DisplayFont,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.em,
)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Double = 0.0) = TextStyle(
    fontFamily = BodyFont,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.em,
)

/** Material 3 type scale with the app's fonts: confident headings, calm body text. */
internal val AppTypography = Typography(
    displayLarge = display(52, 60, FontWeight.ExtraBold, -0.02),
    displayMedium = display(42, 50, FontWeight.ExtraBold, -0.02),
    displaySmall = display(34, 42, FontWeight.Bold, -0.01),
    headlineLarge = display(30, 38, FontWeight.Bold, -0.01),
    headlineMedium = display(26, 34, FontWeight.Bold, -0.01),
    headlineSmall = display(22, 30, FontWeight.Bold),
    titleLarge = display(20, 28, FontWeight.Bold),
    titleMedium = display(16, 24, FontWeight.Bold),
    titleSmall = display(14, 20, FontWeight.SemiBold),
    bodyLarge = body(16, 24),
    bodyMedium = body(14, 20),
    bodySmall = body(12, 16),
    labelLarge = display(14, 20, FontWeight.Bold, 0.01),
    labelMedium = display(12, 16, FontWeight.SemiBold, 0.02),
    labelSmall = display(11, 16, FontWeight.SemiBold, 0.03),
)
