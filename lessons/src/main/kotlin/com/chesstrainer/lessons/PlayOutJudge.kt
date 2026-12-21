package com.chesstrainer.lessons

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.game.GameStatus
import com.chesstrainer.core.model.Color
import com.chesstrainer.engine.EngineScore

/** State of a [LessonStep.PlayOut] after a move. */
sealed interface PlayOutVerdict {
    data object Ongoing : PlayOutVerdict
    data class Passed(val message: String) : PlayOutVerdict
    data class Failed(val message: String) : PlayOutVerdict
}

/** Decides whether a play-out goal is met, missed or still open. Pure: the caller supplies the engine score. */
object PlayOutJudge {

    /** Below this advantage (centipawns, user's view) a winning goal counts as thrown away. */
    internal const val WIN_KEPT_CP = 300
    private const val WIN_SLIPPED = "The win slipped away. Try again."

    /** Below minus this advantage a hold goal counts as lost. */
    internal const val HOLD_LOST_CP = 300

    /**
     * After the user's move. [userScore] is the engine's view of the position from the user's side;
     * null when the game is over and no search was needed.
     */
    fun afterUserMove(goal: PlayGoal, game: Game, userColor: Color, userScore: EngineScore?): PlayOutVerdict {
        if (game.isOver) return finished(goal, game, userColor)
        val advantage = userScore?.centipawns
        val movesUsed = userMoves(game, userColor)
        return when (goal) {
            is PlayGoal.Checkmate -> checkmateVerdict(goal, advantage, movesUsed)

            is PlayGoal.Promote -> promoteVerdict(
                goal,
                advantage,
                movesUsed,
                promoted = game.moves.last().promotion != null,
            )

            is PlayGoal.Hold -> holdVerdict(goal, advantage, movesUsed)

            is PlayGoal.KeepEdge -> keepEdgeVerdict(goal, advantage, movesUsed)
        }
    }

    private fun checkmateVerdict(goal: PlayGoal.Checkmate, advantage: Int?, movesUsed: Int): PlayOutVerdict = when {
        winSlipped(advantage) -> PlayOutVerdict.Failed(WIN_SLIPPED)
        movesUsed >= goal.maxUserMoves -> PlayOutVerdict.Failed("Out of moves: mate in ${goal.maxUserMoves} or fewer.")
        else -> PlayOutVerdict.Ongoing
    }

    private fun promoteVerdict(
        goal: PlayGoal.Promote,
        advantage: Int?,
        movesUsed: Int,
        promoted: Boolean,
    ): PlayOutVerdict = when {
        winSlipped(advantage) -> PlayOutVerdict.Failed(WIN_SLIPPED)
        promoted -> PlayOutVerdict.Passed("Promoted, and the win is safe.")
        movesUsed >= goal.maxUserMoves -> PlayOutVerdict.Failed("Out of moves: promote within ${goal.maxUserMoves}.")
        else -> PlayOutVerdict.Ongoing
    }

    private fun holdVerdict(goal: PlayGoal.Hold, advantage: Int?, movesUsed: Int): PlayOutVerdict = when {
        advantage != null && advantage < -HOLD_LOST_CP -> PlayOutVerdict.Failed("That move loses. Try again.")
        movesUsed >= goal.maxUserMoves -> PlayOutVerdict.Passed("Held for ${goal.maxUserMoves} moves. Well defended.")
        else -> PlayOutVerdict.Ongoing
    }

    private fun keepEdgeVerdict(goal: PlayGoal.KeepEdge, advantage: Int?, movesUsed: Int): PlayOutVerdict = when {
        advantage != null && advantage < goal.minAdvantageCp -> PlayOutVerdict.Failed(
            "Your advantage slipped. Try again.",
        )

        movesUsed >= goal.maxUserMoves -> PlayOutVerdict.Passed(
            "Advantage kept for ${goal.maxUserMoves} moves. Well played.",
        )

        else -> PlayOutVerdict.Ongoing
    }

    private fun winSlipped(advantage: Int?): Boolean = advantage != null && advantage < WIN_KEPT_CP

    /** After the opponent's move: only the end of the game can decide anything. */
    fun afterOpponentMove(goal: PlayGoal, game: Game, userColor: Color): PlayOutVerdict =
        if (game.isOver) finished(goal, game, userColor) else PlayOutVerdict.Ongoing

    /** Moves the user has made since the step started. */
    fun userMoves(game: Game, userColor: Color): Int =
        if (game.startPosition.sideToMove == userColor) (game.ply + 1) / 2 else game.ply / 2

    private fun finished(goal: PlayGoal, game: Game, userColor: Color): PlayOutVerdict {
        val userWon = game.result == GameResult.winFor(userColor)
        val userLost = game.result == GameResult.winFor(userColor.opposite)
        return when {
            userWon -> PlayOutVerdict.Passed("Checkmate!")
            userLost -> PlayOutVerdict.Failed("You were checkmated. Try again.")
            goal is PlayGoal.Hold -> PlayOutVerdict.Passed("Draw. Well defended.")
            else -> PlayOutVerdict.Failed("${drawReason(game.status)}: the game is drawn. Try again.")
        }
    }

    private fun drawReason(status: GameStatus): String = when (status) {
        GameStatus.STALEMATE -> "Stalemate"
        GameStatus.INSUFFICIENT_MATERIAL -> "Not enough material"
        GameStatus.THREEFOLD_REPETITION -> "Repetition"
        GameStatus.FIFTY_MOVE_RULE -> "50-move rule"
        else -> "Draw"
    }
}

/** The same score seen by the other side: engines report scores for the side to move. */
fun EngineScore.fromOtherSide(): EngineScore = when (this) {
    is EngineScore.Centipawns -> EngineScore.Centipawns(-value)
    is EngineScore.Mate -> EngineScore.Mate(-moves)
}
