package com.chesstrainer.app.feature.review

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.chesstrainer.review.GameReview
import kotlin.math.roundToInt

/** Height of the evaluation bar under the board. */
val EVAL_BAR_HEIGHT = 6.dp

/** White's and Black's share of the bar: boxwood and ebony, clear on light and dark screens. */
private val WHITE_SIDE = Color(0xFFEBDDC1)
private val BLACK_SIDE = Color(0xFF3B332D)

private val GRAPH_HEIGHT = 84.dp
private val GRAPH_LINE = 2.dp
private val ERROR_DOT = 4.dp

/** Thin evaluation bar: White's winning chance ([whiteWin], 0..1) fills it from the left. */
@Composable
fun EvalBar(whiteWin: Double, description: String) {
    val share by animateFloatAsState(whiteWin.toFloat().coerceIn(0f, 1f), label = "eval")
    Canvas(Modifier.fillMaxWidth().height(EVAL_BAR_HEIGHT).semantics { contentDescription = description }) {
        drawRect(BLACK_SIDE)
        drawRect(WHITE_SIDE, size = Size(size.width * share, size.height))
    }
}

/**
 * The course of the game as a line: White's winning chance after each move, with dots on errors
 * and a marker on the move on screen. Tapping jumps to the nearest move.
 */
@Composable
fun EvalGraph(review: GameReview, shownPly: Int, onGoToPly: (Int) -> Unit, modifier: Modifier = Modifier) {
    val plies = review.evals.size
    val currentOnGoToPly by rememberUpdatedState(onGoToPly)
    val colors = MaterialTheme.colorScheme
    Canvas(
        modifier
            .fillMaxWidth()
            .height(GRAPH_HEIGHT)
            .semantics { contentDescription = "Course of the game. Tap to go to a move." }
            .pointerInput(plies) {
                detectTapGestures { offset -> plyAt(offset.x, size.width, plies)?.let(currentOnGoToPly) }
            },
    ) {
        if (plies < 2) return@Canvas
        // Room for a dot at the very top, bottom and ends.
        val inset = ERROR_DOT.toPx()
        val stepX = (size.width - inset * 2) / (plies - 1)
        fun point(ply: Int): Offset {
            val y = inset + (size.height - inset * 2) * (1f - review.whiteWinChance(ply).toFloat())
            return Offset(inset + ply * stepX, y)
        }

        drawLine(colors.outlineVariant, Offset(0f, center.y), Offset(size.width, center.y), 1.dp.toPx())
        val marker = point(shownPly).x
        drawLine(colors.onSurfaceVariant, Offset(marker, 0f), Offset(marker, size.height), 1.dp.toPx())
        val line = Path().apply {
            moveTo(point(0).x, point(0).y)
            for (ply in 1 until plies) lineTo(point(ply).x, point(ply).y)
        }
        drawPath(line, colors.onSurface, style = Stroke(GRAPH_LINE.toPx(), join = StrokeJoin.Round))
        review.moves.filter { it.moveClass.isError }.forEach {
            drawCircle(colors.error, ERROR_DOT.toPx(), point(it.ply))
        }
    }
}

private fun plyAt(x: Float, width: Int, plies: Int): Int? {
    if (plies < 2 || width <= 0) return null
    return (x / width * (plies - 1)).roundToInt().coerceIn(0, plies - 1)
}
