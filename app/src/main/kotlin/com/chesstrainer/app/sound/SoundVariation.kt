package com.chesstrainer.app.sound

import kotlin.random.Random

/**
 * Tiny random changes in pitch and loudness for piece sounds, so repeated moves sound like real
 * pieces on a board instead of the same recording again and again. Tones (end, promotion) stay exact.
 */
class SoundVariation(private val random: Random = Random.Default) {

    data class Playback(val rate: Float, val volume: Float)

    fun next(sound: GameSound): Playback {
        if (sound !in VARIED) return Playback(rate = 1f, volume = 1f)
        val rate = 1f + (random.nextFloat() * 2 - 1) * RATE_SPREAD
        val volume = 1f - random.nextFloat() * VOLUME_DIP
        return Playback(rate, volume)
    }

    private companion object {
        val VARIED = setOf(GameSound.MOVE, GameSound.CAPTURE, GameSound.CASTLE, GameSound.CHECK)
        const val RATE_SPREAD = 0.04f
        const val VOLUME_DIP = 0.12f
    }
}
