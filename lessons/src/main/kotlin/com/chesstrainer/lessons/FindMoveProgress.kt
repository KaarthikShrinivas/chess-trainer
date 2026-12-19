package com.chesstrainer.lessons

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Move

/**
 * Where the user is in a [LessonStep.FindMove]: the moves played so far, how many solution steps
 * are solved, and whether the scripted reply to the last correct move is still to be played.
 */
data class FindMoveProgress(
    val step: LessonStep.FindMove,
    val game: Game = Game.new(step.start),
    val solved: Int = 0,
    val replyDue: Boolean = false,
) {
    val isComplete: Boolean get() = solved == step.solution.size && !replyDue

    /** The move the hint points to, or null when no user move is expected. */
    val expectedMove: Move? get() = if (replyDue) null else step.solution.getOrNull(solved)?.mainMove

    /** The user's move: the next progress when it is accepted, null when it is wrong. */
    fun submit(move: Move): FindMoveProgress? {
        if (replyDue || isComplete) return null
        val current = step.solution[solved]
        if (move !in current.accepted) return null
        return copy(game = game.play(move), solved = solved + 1, replyDue = current.reply != null)
    }

    /** Plays the scripted reply that follows the last correct move. */
    fun playReply(): FindMoveProgress {
        check(replyDue) { "No reply is due" }
        val reply = requireNotNull(step.solution[solved - 1].reply)
        return copy(game = game.play(reply), replyDue = false)
    }
}
