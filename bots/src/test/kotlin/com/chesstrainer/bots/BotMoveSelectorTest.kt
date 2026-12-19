package com.chesstrainer.bots

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.EngineLine
import com.chesstrainer.engine.EngineScore
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BotMoveSelectorTest {

    private fun line(rank: Int, uci: String, cp: Int) =
        EngineLine(rank, depth = 10, score = EngineScore.Centipawns(cp), moves = listOf(Move.parseUci(uci)!!))

    private val candidates = listOf(line(1, "e2e4", 40), line(2, "d2d4", 35), line(3, "a2a3", -150))

    private fun pickCounts(profile: BotProfile, games: Int = 2_000): Map<String, Int> {
        val selector = BotMoveSelector(Random(42))
        return (1..games).map { selector.select(Position.START, candidates, profile).toUci() }
            .groupingBy { it }.eachCount()
    }

    @Test
    fun strongBotAlmostAlwaysPlaysTopMoves() {
        val counts = pickCounts(BotCatalog.byId("titan")!!)
        assertEquals(0, counts["a2a3"] ?: 0)
        assertTrue((counts["e2e4"] ?: 0) > (counts["d2d4"] ?: 0))
    }

    @Test
    fun weakBotMakesMoreMistakes() {
        val weak = pickCounts(BotCatalog.byId("sprout")!!)["a2a3"] ?: 0
        val medium = pickCounts(BotCatalog.byId("lena")!!)["a2a3"] ?: 0
        assertTrue(weak > medium, "weak=$weak medium=$medium")
    }

    @Test
    fun alwaysReturnsLegalMoveEvenWithBadEngineOutput() {
        val selector = BotMoveSelector(Random(1))
        val bogus = listOf(line(1, "e2e5", 100)) // illegal
        repeat(50) {
            val move = selector.select(Position.START, bogus, BotCatalog.all.last())
            assertTrue(Position.START.isLegal(move))
        }
    }

    @Test
    fun attackerPrefersCheckBetweenEqualMoves() {
        val position = Position.fromFen("4k3/8/8/8/8/8/3Q4/4K3 w - - 0 1")
        val lines = listOf(line(1, "d2d3", 900), line(2, "d2e2", 900)) // e2 gives check
        val attacker = BotCatalog.byId("sage")!!.copy(style = BotStyle.ATTACKER)
        val picks = (1..200).map { BotMoveSelector(Random(it)).select(position, lines, attacker).toUci() }
        assertTrue(picks.count { it == "d2e2" } > picks.count { it == "d2d3" })
    }
}
