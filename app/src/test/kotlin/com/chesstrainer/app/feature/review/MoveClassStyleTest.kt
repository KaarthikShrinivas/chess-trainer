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
    fun verdictNamesTheBetterMoveAndTheAccuracy() {
        val played = Move.parseUci("g8f6")!!
        val best = Move.parseUci("g7g6")!!
        val move = MoveReview(6, Color.BLACK, played, "Nf6", MoveClass.BLUNDER, 5.0, 0.5, 0.0, best, "g6")
        assertEquals("is a blunder", move.moveClass.verdict)
        assertEquals("Best was g6. Accuracy 5", verdictDetail(move, null))
        assertEquals("Accuracy 5", verdictDetail(move.copy(san = "g6", moveClass = MoveClass.BEST), null))
        assertEquals("g6 was much better", momentText(move))
    }

    @Test
    fun accuracyIsAWholeNumberOrADash() {
        assertEquals("88", accuracyText(87.6))
        assertEquals("–", accuracyText(null))
    }
}
