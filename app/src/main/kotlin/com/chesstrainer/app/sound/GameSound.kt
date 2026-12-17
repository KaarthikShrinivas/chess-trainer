package com.chesstrainer.app.sound

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position

/** Board sounds. Each maps to a file in res/raw made by scripts/generate-sounds.py. */
enum class GameSound {
    MOVE,
    CAPTURE,
    CASTLE,
    CHECK,
    PROMOTE,
    GAME_END,
}

/** Picks the sound for a move. Check wins over everything, then promotion, castling, capture. */
fun soundForMove(before: Position, move: Move, after: Position): GameSound = when {
    after.isInCheck() -> GameSound.CHECK
    move.promotion != null -> GameSound.PROMOTE
    before.isCastling(move) -> GameSound.CASTLE
    before.isCapture(move) -> GameSound.CAPTURE
    else -> GameSound.MOVE
}

/** Plays board sounds. */
fun interface SoundPlayer {
    fun play(sound: GameSound)
}

/** Silent player for previews, tests and screenshots. */
val NoSoundPlayer = SoundPlayer { }
