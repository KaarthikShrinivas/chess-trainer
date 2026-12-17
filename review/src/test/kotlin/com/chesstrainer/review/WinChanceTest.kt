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
        assertEquals(1.0, WinChance.of(EngineScore.Mate(3)))
        assertEquals(0.0, WinChance.of(EngineScore.Mate(-2)))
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
}
