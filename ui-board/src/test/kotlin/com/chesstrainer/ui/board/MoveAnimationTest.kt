package com.chesstrainer.ui.board

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Fen
import com.chesstrainer.core.position.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MoveAnimationTest {

    private fun move(uci: String) = Move.parseUci(uci)!!
    private fun sq(name: String) = Square.parse(name)!!

    @Test
    fun normalMoveSlidesOnePiece() {
        val before = Position.START
        val slides = slidesFor(before, before.play(move("e2e4")), move("e2e4"))
        assertEquals(listOf(sq("e2") to sq("e4")), slides.map { it.from to it.to })
    }

    @Test
    fun castlingSlidesKingAndRook() {
        val before = Fen.parse("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val castle = move("e1g1")
        val slides = slidesFor(before, before.play(castle), castle)
        assertEquals(setOf(sq("e1") to sq("g1"), sq("h1") to sq("f1")), slides.map { it.from to it.to }.toSet())
    }

    @Test
    fun noSlideWhenPositionDidNotComeFromMove() {
        val afterE4 = Position.START.play(move("e2e4"))
        // Undo: going back to the start position with e2e4 still reported as the last move.
        assertTrue(slidesFor(afterE4, Position.START, move("e2e4")).isEmpty())
    }
}
