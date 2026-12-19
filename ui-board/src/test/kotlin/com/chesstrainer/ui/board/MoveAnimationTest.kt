package com.chesstrainer.ui.board

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Fen
import com.chesstrainer.core.position.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MoveAnimationTest {

    private fun move(uci: String) = Move.parseUci(uci)!!
    private fun sq(name: String) = Square.parse(name)!!
    private fun PositionTransition.paths() = slides.map { it.from to it.to }.toSet()

    private fun play(vararg uci: String): Position = uci.fold(Position.START) { pos, m -> pos.play(move(m)) }

    @Test
    fun normalMoveSlidesOnePiece() {
        val t = transitionBetween(Position.START, play("e2e4"))
        assertEquals(setOf(sq("e2") to sq("e4")), t.paths())
        assertTrue(t.fadeIns.isEmpty() && t.fadeOuts.isEmpty())
    }

    @Test
    fun stepBackSlidesPieceHomeAndCapturedPieceFadesIn() {
        val beforeCapture = play("e2e4", "d7d5")
        val afterCapture = beforeCapture.play(move("e4d5"))
        val back = transitionBetween(afterCapture, beforeCapture)
        assertEquals(setOf(sq("d5") to sq("e4")), back.paths())
        assertEquals(listOf(PieceFade(Piece(Color.BLACK, PieceType.PAWN), sq("d5"))), back.fadeIns)
    }

    @Test
    fun castlingSlidesKingAndRook() {
        val before = Fen.parse("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val t = transitionBetween(before, before.play(move("e1g1")))
        assertEquals(setOf(sq("e1") to sq("g1"), sq("h1") to sq("f1")), t.paths())
    }

    @Test
    fun jumpAcrossSeveralMovesSlidesEveryMovedPiece() {
        val t = transitionBetween(Position.START, play("e2e4", "e7e5", "g1f3", "b8c6"))
        assertEquals(
            setOf(sq("e2") to sq("e4"), sq("e7") to sq("e5"), sq("g1") to sq("f3"), sq("b8") to sq("c6")),
            t.paths(),
        )
    }

    @Test
    fun samePositionHasNoAnimation() {
        assertTrue(transitionBetween(Position.START, Position.START).isEmpty)
    }
}
