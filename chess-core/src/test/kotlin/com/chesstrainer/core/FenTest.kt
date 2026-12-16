package com.chesstrainer.core

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.FenException
import com.chesstrainer.core.position.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FenTest {

    @Test
    fun roundTripsStartPosition() {
        assertEquals(Position.START_FEN, Position.fromFen(Position.START_FEN).toFen())
    }

    @Test
    fun updatesFieldsAfterDoublePush() {
        val after = Position.START.play(Move.parseUci("e2e4")!!)
        assertEquals("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1", after.toFen())
        assertEquals(Color.BLACK, after.sideToMove)
        assertEquals(Square.parse("e3"), after.enPassantSquare)
    }

    @Test
    fun acceptsFourFieldFen() {
        val position = Position.fromFen("8/8/8/8/8/8/8/K6k w - -")
        assertEquals(0, position.halfmoveClock)
        assertEquals(1, position.fullmoveNumber)
    }

    @Test
    fun rejectsMalformedFen() {
        listOf(
            "",
            "8/8/8/8/8/8/8/8 w - - 0 1", // no kings
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP w KQkq - 0 1", // 7 ranks
            "rnbqkbnr/pppppppp/9/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", // bad digit
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR x KQkq - 0 1", // bad side
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkx - 0 1", // bad castling
            "P3k3/8/8/8/8/8/8/4K3 w - - 0 1", // pawn on back rank
        ).forEach { fen -> assertFailsWith<FenException>(fen) { Position.fromFen(fen) } }
    }
}
