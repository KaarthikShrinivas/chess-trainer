package com.chesstrainer.engine

import com.chesstrainer.core.model.Move
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UciParserTest {

    @Test
    fun parsesCentipawnLine() {
        val line = UciParser.parseInfo("info depth 12 seldepth 18 multipv 2 score cp -35 nodes 1000 pv e7e5 g1f3")!!
        assertEquals(2, line.rank)
        assertEquals(12, line.depth)
        assertEquals(EngineScore.Centipawns(-35), line.score)
        assertEquals(listOf(Move.parseUci("e7e5"), Move.parseUci("g1f3")), line.moves)
    }

    @Test
    fun parsesMateAndDefaultsRankToOne() {
        val line = UciParser.parseInfo("info depth 5 score mate -2 pv h7h6 d1h5")!!
        assertEquals(1, line.rank)
        assertEquals(EngineScore.Mate(-2), line.score)
    }

    @Test
    fun ignoresBoundsAndLinesWithoutPv() {
        assertNull(UciParser.parseInfo("info depth 10 score cp 20 lowerbound pv e2e4"))
        assertNull(UciParser.parseInfo("info string NNUE evaluation enabled"))
        assertNull(UciParser.parseInfo("info depth 3 currmove e2e4 currmovenumber 1"))
        assertNull(UciParser.parseInfo("info depth 3 score cp 10 pv zz99"))
    }

    @Test
    fun parsesBestMove() {
        assertEquals(Move.parseUci("e2e4"), UciParser.parseBestMove("bestmove e2e4 ponder e7e5"))
        assertNull(UciParser.parseBestMove("bestmove (none)"))
    }

    @Test
    fun ordersScoresWithMatesOutside() {
        val ordered = listOf(
            EngineScore.Mate(-1),
            EngineScore.Mate(-5),
            EngineScore.Centipawns(-300),
            EngineScore.Centipawns(50),
            EngineScore.Mate(6),
            EngineScore.Mate(2),
        )
        assertEquals(ordered, ordered.shuffled().sorted())
        assertTrue(EngineScore.Mate(1) > EngineScore.Centipawns(5_000))
    }
}
