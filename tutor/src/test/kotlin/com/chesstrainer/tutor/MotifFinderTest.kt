package com.chesstrainer.tutor

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.EngineScore
import kotlin.test.Test
import kotlin.test.assertEquals

class MotifFinderTest {

    private fun find(fen: String, vararg uci: String, score: EngineScore? = null): MotifHit =
        MotifFinder.find(Position.fromFen(fen), uci.map { requireNotNull(Move.parseUci(it)) }, score)

    private fun sq(name: String) = requireNotNull(Square.parse(name))

    @Test
    fun knightForkOfKingAndRook() {
        val hit = find("r3k3/8/8/1N6/8/8/8/4K3 w - - 0 1", "b5c7", "e8d7", "c7a8")
        assertEquals(Motif.FORK, hit.motif)
        assertEquals(0, hit.moveIndex)
        assertEquals(sq("c7"), hit.square)
        assertEquals(listOf(sq("e8"), sq("a8")), hit.targets)
        assertEquals(5, hit.materialGain)
    }

    @Test
    fun takingAnUndefendedPiece() {
        val hit = find("4k3/8/8/3b4/8/8/8/3QK3 w - - 0 1", "d1d5", "e8e7")
        assertEquals(Motif.FREE_PIECE, hit.motif)
        assertEquals(sq("d5"), hit.square)
    }

    @Test
    fun capturingALooseQueenIsAFreePieceEvenIfItThenHitsMore() {
        val fen = "r3k2r/ppp2ppp/2n5/1N1q4/8/8/PPP2PPP/R2QK2R w KQkq - 0 12"
        val hit = find(fen, "d1d5", "e8e7", "b5c7")
        assertEquals(Motif.FREE_PIECE, hit.motif)
    }

    @Test
    fun rookSkeweringKingAndRook() {
        val skewer = find("8/r3k3/8/8/8/8/8/6KR w - - 0 1", "h1h7", "e7d6", "h7a7")
        assertEquals(Motif.SKEWER, skewer.motif)
    }

    @Test
    fun backRankMate() {
        val hit = find("6k1/5ppp/8/8/8/8/8/R5K1 w - - 0 1", "a1a8", score = EngineScore.Mate(1))
        assertEquals(Motif.BACK_RANK_MATE, hit.motif)
        assertEquals(1, hit.mateIn)
    }

    @Test
    fun mateElsewhereIsAMatingAttack() {
        val hit = find("7k/8/5K2/8/8/8/8/6Q1 w - - 0 1", "g1g7", score = EngineScore.Mate(1))
        assertEquals(Motif.MATE, hit.motif)
    }

    @Test
    fun bishopPinsKnightToKingAndPawnWinsIt() {
        val hit = find("4k3/7p/2n5/8/3P4/8/8/4KB2 w - - 0 1", "f1b5", "h7h6", "d4d5", "h6h5", "d5c6")
        assertEquals(Motif.PIN, hit.motif)
        assertEquals(listOf(sq("c6"), sq("e8")), hit.targets)
    }

    @Test
    fun discoveredAttackOnTheQueen() {
        val hit = find("4k3/8/8/8/4q3/8/4N3/4R1K1 w - - 0 1", "e2c3", "e8d7", "e1e4")
        assertEquals(Motif.DISCOVERED_ATTACK, hit.motif)
        assertEquals(sq("e1"), hit.square)
        assertEquals(listOf(sq("e4")), hit.targets)
    }

    @Test
    fun aForkThatWinsNothingIsNotReported() {
        // The knight attacks two pawns, but the line wins no material.
        val hit = find("4k3/8/8/2p1p3/8/8/8/3NK3 w - - 0 1", "d1e3", "e8d7")
        assertEquals(Motif.POSITIONAL, hit.motif)
    }

    @Test
    fun quietMoveIsPositional() {
        val hit = find(Position.START.toFen(), "e2e4", "e7e5", score = EngineScore.Centipawns(30))
        assertEquals(Motif.POSITIONAL, hit.motif)
    }

    @Test
    fun illegalMovesCutTheLine() {
        val hit = find("4k3/8/8/3b4/8/8/8/3QK3 w - - 0 1", "d1d5", "a1a2")
        assertEquals(Motif.FREE_PIECE, hit.motif)
    }
}
