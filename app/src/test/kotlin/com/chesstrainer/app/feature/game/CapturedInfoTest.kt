package com.chesstrainer.app.feature.game

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.position.Fen
import com.chesstrainer.core.position.MaterialBalance
import kotlin.test.Test
import kotlin.test.assertEquals

class CapturedInfoTest {

    @Test
    fun showsOpponentPiecesAndLeadOnlyForSideAhead() {
        // White took a black knight; Black took nothing.
        val balance = MaterialBalance.of(Fen.parse("r1bqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"))
        assertEquals(
            CapturedInfo(listOf(Piece(Color.BLACK, PieceType.KNIGHT)), 3),
            CapturedInfo.of(balance, Color.WHITE),
        )
        assertEquals(CapturedInfo(emptyList(), 0), CapturedInfo.of(balance, Color.BLACK))
    }
}
