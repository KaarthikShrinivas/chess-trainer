package com.chesstrainer.review

import com.chesstrainer.engine.EngineScore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WinChanceTest {

    @Test
    fun scoresMapToWinChances() {
        assertEquals(0.5, WinChance.of(EngineScore.Centipawns(0)), 1e-9)
        assertTrue(WinChance.of(EngineScore.Centipawns(300)) > 0.7)
        assertTrue(WinChance.of(EngineScore.Mate(3)) in 0.99..1.0)
        assertTrue(WinChance.of(EngineScore.Mate(-2)) in 0.0..0.01)
        // A faster mate is (slightly) better than a slower one, never a different result.
        assertTrue(WinChance.of(EngineScore.Mate(1)) > WinChance.of(EngineScore.Mate(12)))
        assertEquals(0.0, WinChance.of(EngineScore.Mate(0))) // checkmated
    }

    @Test
    fun accuracyFallsWithLostWinningChance() {
        assertEquals(100.0, WinChance.moveAccuracy(0.6, 0.6), 0.01)
        assertEquals(100.0, WinChance.moveAccuracy(0.5, 0.7), 0.01) // gains never hurt
        val small = WinChance.moveAccuracy(0.6, 0.55)
        val big = WinChance.moveAccuracy(0.6, 0.2)
        assertTrue(small in 70.0..90.0, "small=$small")
        assertTrue(big < 20.0, "big=$big")
    }

    @Test
    fun gameAccuracyPunishesBigErrors() {
        assertEquals(null, WinChance.gameAccuracy(emptyList()))
        assertEquals(100.0, WinChance.gameAccuracy(listOf(100.0, 100.0))!!, 0.01)
        val withBlunder = WinChance.gameAccuracy(listOf(100.0, 100.0, 100.0, 5.0))!!
        assertTrue(withBlunder < 70.0, "withBlunder=$withBlunder") // plain mean would be 76
    }

    @Test
    fun sharpPositionsWeighMoreThanCalmOnes() {
        val calm = WinChance.volatilityWeights(List(21) { 0.5 })
        assertEquals(20, calm.size)
        assertTrue(calm.all { it == 0.5 })
        val swing = WinChance.volatilityWeights(List(10) { 0.5 } + List(11) { if (it % 2 == 0) 0.9 else 0.2 })
        assertTrue(swing.last() > swing.first(), "swing=$swing")
        // An error in a sharp moment costs more than the same error in a calm one.
        val calmFirst = WinChance.gameAccuracy(listOf(40.0, 100.0), listOf(0.5, 10.0))!!
        val sharpFirst = WinChance.gameAccuracy(listOf(40.0, 100.0), listOf(10.0, 0.5))!!
        assertTrue(sharpFirst < calmFirst)
    }
}
