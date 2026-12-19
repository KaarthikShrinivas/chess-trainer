package com.chesstrainer.app.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import com.chesstrainer.app.R

/**
 * Plays board sounds with low latency. All sounds are loaded once, up front.
 * Failures are logged and ignored: a missing sound must never break a game.
 */
class SoundPoolPlayer(
    context: Context,
    private val settings: SoundSettings,
    private val variation: SoundVariation = SoundVariation(),
) : SoundPlayer {

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val soundIds: Map<GameSound, Int> = GameSound.entries.associateWith { sound ->
        pool.load(context.applicationContext, resourceFor(sound), 1)
    }

    override fun play(sound: GameSound) {
        if (!settings.enabled.value) return
        val id = soundIds[sound] ?: return
        val playback = variation.next(sound)
        val volume = VOLUME * playback.volume
        if (pool.play(id, volume, volume, 1, 0, playback.rate) == 0) {
            Log.w(
                TAG,
                "Could not play $sound (still loading?)",
            )
        }
    }

    private fun resourceFor(sound: GameSound): Int = when (sound) {
        GameSound.MOVE -> R.raw.sound_move
        GameSound.CAPTURE -> R.raw.sound_capture
        GameSound.CASTLE -> R.raw.sound_castle
        GameSound.CHECK -> R.raw.sound_check
        GameSound.PROMOTE -> R.raw.sound_promote
        GameSound.GAME_END -> R.raw.sound_game_end
    }

    private companion object {
        const val TAG = "SoundPoolPlayer"
        const val MAX_STREAMS = 4
        const val VOLUME = 1f
    }
}
