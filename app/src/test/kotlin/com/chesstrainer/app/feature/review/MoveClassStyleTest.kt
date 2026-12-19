package com.chesstrainer.app.feature.review

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.review.MoveClass
import com.chesstrainer.review.MoveReview
import com.chesstrainer.review.PositionEval
import kotlin.test.Test
import kotlin.test.assertEquals

class MoveClassStyleTest {

    @Test
    fun evalTextIsFromWhitesSide() {
        assertEquals("+1.3", evalText(PositionEval(EngineScore.Centipawns(130)), whiteToMove = true))
        assertEquals("-1.3", evalText(PositionEval(EngineScore.Centipawns(130)), whiteToMove = false))
        assertEquals("0.0", evalText(PositionEval(EngineScore.Centipawns(0)), whiteToMove = true))
        assertEquals("M2", evalText(PositionEval(EngineScore.Mate(2)), whiteToMove = true))
        assertEquals("-M2", evalText(PositionEval(EngineScore.Mate(2)), whiteToMove = false))
        assertEquals("1-0", evalText(PositionEval.CHECKMATED, whiteToMove = false))
    }

    @Test
    fun explanationNamesTheBetterMove() {
        val move =
            MoveReview(
                6, Color.BLACK, Move.parseUci("g8f6")!!, "Nf6", MoveClass.BLUNDER, 5.0, 0.5, 0.0,
                Move.parseUci(
                    "g7g6",
                ),
                "g6",
            )
        assertEquals("Nf6 is a blunder. Best was g6.", explain(move, null))
        assertEquals("g6 is the best move.", explain(move.copy(san = "g6", moveClass = MoveClass.BEST), null))
    }
}
