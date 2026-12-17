package com.chesstrainer.app.feature.review

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chesstrainer.review.GameReview
import kotlin.math.roundToInt

private val WHITE_SIDE = Color(0xFFEDEFF1)
private val BLACK_SIDE = Color(0xFF3A4149)
private val MID_LINE = Color(0x55A7B0B8)
private val MARKER = Color(0xFF3FB5A3)

/**
 * Vertical evaluation bar beside the board: White's share fills from White's side.
 * [whiteWin] is White's winning chance (0..1); it animates between moves.
 */
@Composable
fun EvalBar(whiteWin: Double, label: String, whiteAtBottom: Boolean, height: Dp, modifier: Modifier = Modifier) {
    val share by animateFloatAsState(whiteWin.toFloat().coerceIn(0f, 1f), label = "eval")
    Box(modifier.size(width = 18.dp, height = height)) {
        Canvas(Modifier.size(width = 18.dp, height = height)) {
            drawRect(BLACK_SIDE)
            val whiteHeight = size.height * share
            val top = if (whiteAtBottom) size.height - whiteHeight else 0f
            drawRect(WHITE_SIDE, Offset(0f, top), Size(size.width, whiteHeight))
        }
        val whiteAhead = whiteWin >= 0.5
        Text(
            text = label,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = if (whiteAhead) BLACK_SIDE else WHITE_SIDE,
            modifier = Modifier.align(if (whiteAhead == whiteAtBottom) Alignment.BottomCenter else Alignment.TopCenter),
        )
    }
}

/**
 * Evaluation over the whole game: White's winning chance after each move, with a marker on the
 * move on screen and coloured dots on errors. Tapping jumps to the nearest move.
 */
@Composable
fun EvalGraph(review: GameReview, shownPly: Int, onGoToPly: (Int) -> Unit, modifier: Modifier = Modifier) {
    val plies = review.evals.size
    val currentOnGoToPly by rememberUpdatedState(onGoToPly)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(BLACK_SIDE)
            .pointerInput(plies) {
                detectTapGestures { offset ->
                    if (plies > 1) currentOnGoToPly((offset.x / size.width * (plies - 1)).roundToInt().coerceIn(0, plies - 1))
                }
            },
    ) {
        if (plies < 2) return@Canvas
        val stepX = size.width / (plies - 1)
        fun point(ply: Int) = Offset(ply * stepX, size.height * (1f - review.whiteWinChance(ply).toFloat()))

        val area = Path().apply {
            moveTo(0f, size.height)
            for (ply in 0 until plies) lineTo(point(ply).x, point(ply).y)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(area, WHITE_SIDE)
        drawLine(MID_LINE, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = 1.dp.toPx())

        review.moves.filter { it.moveClass.isError }.forEach { move ->
            drawCircle(move.moveClass.color, 3.dp.toPx(), point(move.ply))
        }
        val x = shownPly * stepX
        drawLine(MARKER, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
    }
}
