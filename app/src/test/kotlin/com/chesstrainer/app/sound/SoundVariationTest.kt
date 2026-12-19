package com.chesstrainer.app.sound

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SoundVariationTest {
    @Test
    fun pieceSoundsVaryWithinSmallBounds() {
        val variation = SoundVariation(Random(1))
        val plays = List(200) { variation.next(GameSound.MOVE) }
        assertTrue(plays.all { it.rate in 0.96f..1.04f && it.volume in 0.88f..1f })
        assertTrue(plays.map { it.rate }.distinct().size > 1)
    }

    @Test
    fun tonesStayExact() {
        assertEquals(SoundVariation.Playback(1f, 1f), SoundVariation(Random(1)).next(GameSound.GAME_END))
    }
}
