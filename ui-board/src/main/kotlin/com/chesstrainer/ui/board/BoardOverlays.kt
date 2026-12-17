package com.chesstrainer.ui.board

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import com.chesstrainer.core.model.Square
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** An arrow from one square to another, e.g. the engine's best move. */
@Immutable
data class BoardArrow(val from: Square, val to: Square, val color: Color)

/** A small round mark in the corner of a square, e.g. "??" for a blunder. */
@Immutable
data class SquareBadge(val square: Square, val text: String, val color: Color)

private const val ARROW_WIDTH = 0.16f
private const val ARROW_HEAD_LENGTH = 0.42f
private const val ARROW_HEAD_HALF_WIDTH = 0.26f
private const val BADGE_RADIUS = 0.2f
private const val BADGE_TEXT = 0.22f

/** Draws an arrow between square centres, stopping the shaft where the head begins. */
internal fun DrawScope.drawArrow(from: Offset, to: Offset, cell: Float, color: Color) {
    val angle = atan2(to.y - from.y, to.x - from.x)
    val headLength = cell * ARROW_HEAD_LENGTH
    val shaftEnd = Offset(to.x - cos(angle) * headLength, to.y - sin(angle) * headLength)
    drawLine(color, from, shaftEnd, strokeWidth = cell * ARROW_WIDTH, cap = StrokeCap.Round)

    val half = cell * ARROW_HEAD_HALF_WIDTH
    val normal = Offset(-sin(angle), cos(angle))
    val head = Path().apply {
        moveTo(to.x, to.y)
        lineTo(shaftEnd.x + normal.x * half, shaftEnd.y + normal.y * half)
        lineTo(shaftEnd.x - normal.x * half, shaftEnd.y - normal.y * half)
        close()
    }
    drawPath(head, color)
}

/** Draws a badge centred on the top-right corner of the square at [topLeft]. */
internal fun DrawScope.drawBadge(topLeft: Offset, cell: Float, badge: SquareBadge, measurer: TextMeasurer) {
    val radius = cell * BADGE_RADIUS
    val center = Offset(topLeft.x + cell - radius * 0.9f, topLeft.y + radius * 0.9f)
    drawCircle(Color.White, radius * 1.12f, center)
    drawCircle(badge.color, radius, center)
    val style = TextStyle(color = Color.White, fontSize = (cell * BADGE_TEXT).toSp(), fontWeight = FontWeight.Bold)
    val layout = measurer.measure(badge.text, style)
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}
