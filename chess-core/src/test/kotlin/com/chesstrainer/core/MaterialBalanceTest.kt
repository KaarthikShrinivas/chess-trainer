package com.chesstrainer.core

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.position.Fen
import com.chesstrainer.core.position.MaterialBalance
import com.chesstrainer.core.position.Position
import kotlin.test.Test
import kotlin.test.assertEquals

class MaterialBalanceTest {

    @Test
    fun startPositionIsEven() {
        val balance = MaterialBalance.of(Position.START)
        assertEquals(emptyList(), balance.capturedByWhite)
        assertEquals(emptyList(), balance.capturedByBlack)
        assertEquals(0, balance.whiteLead)
    }

    @Test
    fun listsCapturesWeakestFirstAndLead() {
        // White has taken a knight and a pawn; Black has taken a pawn.
        val balance = MaterialBalance.of(Fen.parse("r1bqkbnr/ppp2ppp/8/8/8/8/PPPP1PPP/RNBQKBNR w KQkq - 0 1"))
        assertEquals(listOf(PieceType.PAWN, PieceType.PAWN, PieceType.KNIGHT), balance.capturedByWhite)
        assertEquals(listOf(PieceType.PAWN), balance.capturedByBlack)
        assertEquals(4, balance.leadFor(Color.WHITE))
        assertEquals(-4, balance.leadFor(Color.BLACK))
    }

    @Test
    fun promotedQueenCountsAsThePawnNotACapture() {
        // White promoted a pawn to a second queen; nothing captured by Black.
        val balance = MaterialBalance.of(Fen.parse("Q3k3/8/8/8/8/8/1PPPPPPP/RNBQKBNR w KQ - 0 1"))
        assertEquals(emptyList(), balance.capturedByBlack)
    }
}
