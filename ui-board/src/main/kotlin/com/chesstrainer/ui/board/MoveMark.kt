package com.chesstrainer.ui.board

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Round move-class mark ("!!", "??", star, tick, ...) used on the board badge and in the review UI.
 *
 * Why not plain Text: a font's line box includes ascent/descent padding, and symbols such as ★ ✓ ≡
 * come from fallback fonts with different metrics, so text-centred marks sit off-centre and vary
 * by device. Here symbols are vector shapes and punctuation is centred on its real ink bounds.
 */

private const val SYMBOL_STAR = "★"
private const val SYMBOL_TICK = "✓"
private const val SYMBOL_BOOK = "≡"
private const val SYMBOL_PLUS = "+"
private const val SYMBOL_CROSS = "×"

/** Stroke width of vector symbols, relative to the mark radius. */
private const val STROKE = 0.2f

/** Ink height of text marks ("!", "??"), relative to the mark radius. */
private const val TEXT_INK_HEIGHT = 0.95f

/** Widest text mark allowed, relative to the radius, so "?!" never touches the rim. */
private const val TEXT_MAX_WIDTH = 1.45f

/** A filled circle of [color] with [symbol] drawn in white, centred on its true middle. */
@Composable
fun MoveMarkIcon(symbol: String, color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Canvas(modifier.size(size)) {
        drawMoveMark(center, this.size.minDimension / 2f, symbol, color)
    }
}

// Symbol sizes as fractions of the mark's radius.
private const val STAR_SIZE = 0.62f
private const val PLUS_SIZE = 0.48f
private const val CROSS_SIZE = 0.38f
private const val BOOK_BAR_WIDTH = 0.16f
private const val STAR_POINTS = 5

/** Draws the mark: circle plus centred symbol. */
fun DrawScope.drawMoveMark(center: Offset, radius: Float, symbol: String, color: Color, ink: Color = Color.White) {
    drawCircle(color, radius, center)
    when (symbol) {
        SYMBOL_STAR -> drawStar(center, radius * STAR_SIZE, ink)
        SYMBOL_TICK -> drawTick(center, radius, ink)
        SYMBOL_BOOK -> drawBookBars(center, radius, ink)
        SYMBOL_PLUS -> drawPlus(center, radius * PLUS_SIZE, radius, ink)
        SYMBOL_CROSS -> drawCross(center, radius * CROSS_SIZE, radius, ink)
        else -> drawCentredText(center, radius, symbol, ink)
    }
}

private fun DrawScope.symbolStroke(radius: Float) =
    Stroke(width = radius * STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** Five-pointed star; nudged down slightly so its visual centre (not its box) is centred. */
private fun DrawScope.drawStar(center: Offset, outer: Float, ink: Color) {
    val inner = outer * 0.45f
    val shiftY = outer * 0.1f
    val path = Path()
    for (i in 0 until STAR_POINTS * 2) {
        val r = if (i % 2 == 0) outer else inner
        val angle = -PI / 2 + i * PI / STAR_POINTS
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + shiftY + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, ink)
}

private fun DrawScope.drawTick(center: Offset, radius: Float, ink: Color) {
    val path = Path().apply {
        moveTo(center.x - radius * 0.42f, center.y + radius * 0.02f)
        lineTo(center.x - radius * 0.12f, center.y + radius * 0.32f)
        lineTo(center.x + radius * 0.44f, center.y - radius * 0.3f)
    }
    drawPath(path, ink, style = symbolStroke(radius))
}

private fun DrawScope.drawBookBars(center: Offset, radius: Float, ink: Color) {
    val half = radius * 0.4f
    val gap = radius * 0.3f
    for (row in -1..1) {
        val y = center.y + row * gap
        drawLine(ink, Offset(center.x - half, y), Offset(center.x + half, y), radius * BOOK_BAR_WIDTH, StrokeCap.Round)
    }
}

private fun DrawScope.drawPlus(center: Offset, half: Float, radius: Float, ink: Color) {
    val width = radius * STROKE
    drawLine(ink, Offset(center.x - half, center.y), Offset(center.x + half, center.y), width, StrokeCap.Round)
    drawLine(ink, Offset(center.x, center.y - half), Offset(center.x, center.y + half), width, StrokeCap.Round)
}

private fun DrawScope.drawCross(center: Offset, half: Float, radius: Float, ink: Color) {
    val width = radius * STROKE
    drawLine(
        ink,
        Offset(center.x - half, center.y - half),
        Offset(center.x + half, center.y + half),
        width,
        StrokeCap.Round,
    )
    drawLine(
        ink,
        Offset(center.x - half, center.y + half),
        Offset(center.x + half, center.y - half),
        width,
        StrokeCap.Round,
    )
}

/** Draws [text] so the middle of its glyph ink (not its line box) sits on [center]. */
private fun DrawScope.drawCentredText(center: Offset, radius: Float, text: String, ink: Color) {
    if (text.isEmpty()) return
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink.toArgb()
        typeface = Typeface.DEFAULT_BOLD
        textSize = radius // provisional, rescaled below
    }
    val bounds = Rect()
    paint.getTextBounds(text, 0, text.length, bounds)
    if (bounds.height() <= 0 || bounds.width() <= 0) return

    val scale = minOf(radius * TEXT_INK_HEIGHT / bounds.height(), radius * TEXT_MAX_WIDTH / bounds.width())
    paint.textSize *= scale
    paint.getTextBounds(text, 0, text.length, bounds)

    val x = center.x - bounds.exactCenterX()
    val y = center.y - bounds.exactCenterY()
    drawIntoCanvas { it.nativeCanvas.drawText(text, x, y, paint) }
}
