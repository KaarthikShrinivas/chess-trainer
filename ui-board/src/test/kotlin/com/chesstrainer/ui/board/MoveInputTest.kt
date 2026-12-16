package com.chesstrainer.ui.board

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import kotlin.test.Test
import kotlin.test.assertEquals

class MoveInputTest {

    private fun sq(name: String) = Square.parse(name)!!

    @Test
    fun selectsOwnPieceThenMoves() {
        val start = Position.START
        assertEquals(TapResult.Selected(sq("e2")), MoveInput.onTap(start, null, sq("e2")))
        assertEquals(TapResult.MoveChosen(Move(sq("e2"), sq("e4"))), MoveInput.onTap(start, sq("e2"), sq("e4")))
        assertEquals(setOf(sq("e3"), sq("e4")), MoveInput.legalTargets(start, sq("e2")))
    }

    @Test
    fun ignoresOpponentPiecesAndEmptySquares() {
        val start = Position.START
        assertEquals(TapResult.Cleared, MoveInput.onTap(start, null, sq("e7")))
        assertEquals(TapResult.Cleared, MoveInput.onTap(start, null, sq("e4")))
        assertEquals(TapResult.Cleared, MoveInput.onTap(start, sq("e2"), sq("e2")))
    }

    @Test
    fun switchesSelectionToAnotherOwnPiece() {
        assertEquals(TapResult.Selected(sq("g1")), MoveInput.onTap(Position.START, sq("e2"), sq("g1")))
    }

    @Test
    fun asksForPromotionPiece() {
        val position = Position.fromFen("7k/4P3/8/8/8/8/8/K7 w - - 0 1")
        assertEquals(TapResult.NeedsPromotion(sq("e7"), sq("e8")), MoveInput.onTap(position, sq("e7"), sq("e8")))
        assertEquals(
            Move(sq("e7"), sq("e8"), PieceType.KNIGHT),
            MoveInput.promotionMove(position, sq("e7"), sq("e8"), PieceType.KNIGHT),
        )
    }
}
