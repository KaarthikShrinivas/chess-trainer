package com.chesstrainer.app.feature.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.chesstrainer.app.sound.GameSound
import com.chesstrainer.app.sound.LocalSoundPlayer
import com.chesstrainer.app.sound.soundForMove
import com.chesstrainer.core.position.Position

/** What was on screen last time, to tell a one-move step forward from a jump. */
private class ShownSnapshot(var position: Position? = null, var ply: Int = 0, var isOver: Boolean = false)

/**
 * Plays a sound when the board moves forward by one move (a move played, or one step forward
 * through history) and when the game ends. Jumps and steps back are silent.
 */
@Composable
fun GameSoundEffect(model: GameScreenModel) {
    val player = LocalSoundPlayer.current
    val previous = remember { ShownSnapshot() }
    LaunchedEffect(model.position, model.shownPly, model.isOver) {
        val before = previous.position
        val move = model.lastMove
        val steppedForward = before != null && move != null && model.shownPly == previous.ply + 1 &&
            before.isLegal(move) && before.play(move) == model.position
        if (steppedForward) player.play(soundForMove(before!!, move!!, model.position))

        val justEnded = before != null && model.isOver && !previous.isOver && model.isLive
        if (justEnded) player.play(GameSound.GAME_END)

        previous.position = model.position
        previous.ply = model.shownPly
        previous.isOver = model.isOver
    }
}
