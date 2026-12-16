package com.chesstrainer.core

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.notation.San
import com.chesstrainer.core.position.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SanTest {

    private fun uci(text: String) = Move.parseUci(text)!!

    @Test
    fun writesPawnPieceAndCaptureMoves() {
        val position = Position.fromFen("rnbqkbnr/ppp1pppp/8/3p4/4P3/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 2")
        assertEquals("exd5", San.write(position, uci("e4d5")))
        assertEquals("Nf3", San.write(position, uci("g1f3")))
        assertEquals("Bb5+", San.write(position, uci("f1b5")))
    }

    @Test
    fun disambiguatesByFileThenRank() {
        val byFile = Position.fromFen("4k3/8/8/8/8/8/4K3/R6R w - - 0 1")
        assertEquals("Rad1", San.write(byFile, uci("a1d1")))
        val byRank = Position.fromFen("4k3/8/8/R7/8/8/8/R3K3 w - - 0 1")
        assertEquals("R1a3", San.write(byRank, uci("a1a3")))
    }

    @Test
    fun writesCastlingPromotionAndMate() {
        val castle = Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        assertEquals("O-O", San.write(castle, uci("e1g1")))
        assertEquals("O-O-O", San.write(castle, uci("e1c1")))
        val promote = Position.fromFen("7k/4P3/8/8/8/8/8/K7 w - - 0 1")
        assertEquals("e8=Q+", San.write(promote, uci("e7e8q")))
        val mate = Position.fromFen("6k1/5ppp/8/8/8/8/8/R5K1 w - - 0 1")
        assertEquals("Ra8#", San.write(mate, uci("a1a8")))
    }

    @Test
    fun parsesCommonVariants() {
        val position = Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        assertEquals(uci("e1g1"), San.parse(position, "0-0"))
        assertEquals(uci("e1c1"), San.parse(position, "O-O-O+"))
        assertEquals(uci("a1a7"), San.parse(position, "Ra7!?"))
        val promote = Position.fromFen("7k/4P3/8/8/8/8/8/K7 w - - 0 1")
        assertEquals(Move(uci("e7e8").from, uci("e7e8").to, PieceType.KNIGHT), San.parse(promote, "e8N"))
    }

    @Test
    fun distinguishesBishopFromBPawn() {
        val position = Position.fromFen("4k3/8/8/2p5/1P6/8/8/2B1K3 w - - 0 1")
        assertEquals(uci("b4c5"), San.parse(position, "bxc5"))
        assertNull(San.parse(position, "Bxc5"))
    }

    @Test
    fun rejectsIllegalAndAmbiguousMoves() {
        val twoRooks = Position.fromFen("4k3/8/8/8/8/8/4K3/R6R w - - 0 1")
        assertNull(San.parse(twoRooks, "Rd1"), "ambiguous without a file hint")
        assertEquals(uci("h1d1"), San.parse(twoRooks, "Rhd1"))
        assertNull(San.parse(Position.START, "e5"))
        assertNull(San.parse(Position.START, "Qh5"))
        assertNull(San.parse(Position.START, "xyz"))
    }

    @Test
    fun acceptsEnPassantSuffix() {
        val position = Position.fromFen("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 2")
        assertEquals(uci("e5d6"), San.parse(position, "exd6 e.p."))
    }
}
