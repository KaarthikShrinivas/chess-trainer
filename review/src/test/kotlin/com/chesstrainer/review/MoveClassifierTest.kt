package com.chesstrainer.review

import kotlin.test.Test
import kotlin.test.assertEquals

class MoveClassifierTest {

    private fun facts(
        before: Double = 0.5,
        after: Double = 0.5,
        best: Boolean = false,
        gap: Double = 0.0,
        book: Boolean = false,
        sacrifice: Boolean = false,
        opponentErred: Boolean = false,
        recapture: Boolean = false,
    ) = MoveFacts(before, after, best, gap, book, sacrifice, opponentErred, recapture)

    private fun classOf(facts: MoveFacts) = MoveClassifier.classify(facts)

    @Test
    fun bookAndBestFamily() {
        assertEquals(MoveClass.BOOK, classOf(facts(book = true)))
        assertEquals(MoveClass.BEST, classOf(facts(best = true)))
        assertEquals(MoveClass.EXCELLENT, classOf(facts(after = 0.49)))
        assertEquals(MoveClass.GREAT, classOf(facts(best = true, gap = 0.3)))
        assertEquals(MoveClass.BRILLIANT, classOf(facts(best = true, sacrifice = true, after = 0.55, before = 0.55)))
    }

    @Test
    fun obviousOrHopelessOnlyMovesAreNotGreat() {
        assertEquals(MoveClass.BEST, classOf(facts(best = true, gap = 0.3, recapture = true)))
        assertEquals(MoveClass.BEST, classOf(facts(before = 0.2, after = 0.2, best = true, gap = 0.15)))
    }

    @Test
    fun noBrilliantWhenAlreadyWinningOrWhenSacrificeFails() {
        assertEquals(MoveClass.BEST, classOf(facts(before = 0.99, after = 0.99, best = true, sacrifice = true)))
        assertEquals(MoveClass.MISTAKE, classOf(facts(before = 0.6, after = 0.45, sacrifice = true)))
    }

    @Test
    fun errorsByWinningChanceLost() {
        assertEquals(MoveClass.GOOD, classOf(facts(after = 0.47)))
        assertEquals(MoveClass.INACCURACY, classOf(facts(after = 0.43)))
        assertEquals(MoveClass.MISTAKE, classOf(facts(after = 0.35)))
        assertEquals(MoveClass.BLUNDER, classOf(facts(after = 0.1)))
    }

    @Test
    fun missWhenNotPunishingButStillOk() {
        assertEquals(MoveClass.MISS, classOf(facts(before = 0.9, after = 0.6, opponentErred = true)))
        assertEquals(MoveClass.BLUNDER, classOf(facts(before = 0.9, after = 0.1, opponentErred = true)))
    }
}
