package com.chesstrainer.app.feature.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.chesstrainer.app.settings.LocalHapticsEnabled
import com.chesstrainer.app.sound.GameSound
import com.chesstrainer.app.sound.LocalSoundPlayer
import com.chesstrainer.app.sound.soundForMove
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position

/** What was on screen last time, to tell a one-move step forward from a jump. */
private class ShownSnapshot(var position: Position? = null, var ply: Int = 0, var isOver: Boolean = false)

/**
 * Plays a sound (and a light haptic tick, if enabled) when the board moves forward by one move (a move played, or one step forward
 * through history) and when the game ends. Jumps and steps back are silent.
 */
@Composable
fun GameSoundEffect(model: GameScreenModel) {
    MoveSoundEffect(model.position, model.lastMove, model.shownPly, isGameOver = model.isOver, isLive = model.isLive)
}

/**
 * Lower-level form of [GameSoundEffect] for screens without a [GameScreenModel], e.g. review.
 *
 * @param ply number of moves applied in [position].
 * @param isGameOver whether the game has ended; the end sound plays when this turns true.
 * @param isLive whether the latest position is on screen (no end sound while browsing).
 */
@Composable
fun MoveSoundEffect(
    position: Position,
    lastMove: Move?,
    ply: Int,
    isGameOver: Boolean = false,
    isLive: Boolean = true,
) {
    val player = LocalSoundPlayer.current
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val previous = remember { ShownSnapshot() }
    LaunchedEffect(position, ply, isGameOver) {
        val before = previous.position
        if (before != null && lastMove != null && isStepForward(before, lastMove, position, ply, previous.ply)) {
            player.play(soundForMove(before, lastMove, position))
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
        val gameJustEnded = isGameOver && !previous.isOver && isLive
        if (before != null && gameJustEnded) player.play(GameSound.GAME_END)

        previous.position = position
        previous.ply = ply
        previous.isOver = isGameOver
    }
}

/** True when [position] is [before] plus [lastMove]: one move forward, not a jump or a step back. */
private fun isStepForward(before: Position, lastMove: Move, position: Position, ply: Int, previousPly: Int): Boolean =
    ply == previousPly + 1 && before.isLegal(lastMove) && before.play(lastMove) == position
