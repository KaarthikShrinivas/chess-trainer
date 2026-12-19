package com.chesstrainer.app.feature.review

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.review.PositionEval
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReviewLayoutTest {

    /** Screen areas (dp) from a small phone to a tablet, both orientations. */
    private val screens = listOf(
        320.dp to 480.dp,
        360.dp to 640.dp,
        393.dp to 780.dp,
        412.dp to 870.dp,
        800.dp to 1200.dp,
    )
        .flatMap { (w, h) -> listOf(w to h, h to w) }

    @Test
    fun boardBarAndGapsAlwaysFitTheScreen() {
        screens.forEach { (width, height) ->
            val board = reviewBoardSize(width, height)
            val rowWidth = board + EVAL_BAR_WIDTH + REVIEW_GAP * 3
            assertTrue(rowWidth <= width, "row $rowWidth wider than $width on ${width}x$height")
            assertTrue(board + REVIEW_GAP * 2 <= height || width < height, "board $board taller than $height")
        }
    }

    @Test
    fun portraitBoardLeavesRoomBelowForTheVerdict() {
        val board: Dp = reviewBoardSize(412.dp, 600.dp) // short, wide window
        assertTrue(board <= 600.dp * 0.62f)
    }

    @Test
    fun barLabelsStayShort() {
        assertEquals("16", evalBarText(PositionEval(EngineScore.Centipawns(1640)), whiteToMove = true))
        assertEquals("1.3", evalBarText(PositionEval(EngineScore.Centipawns(-130)), whiteToMove = true))
        assertEquals("M2", evalBarText(PositionEval(EngineScore.Mate(-2)), whiteToMove = true))
    }
}
