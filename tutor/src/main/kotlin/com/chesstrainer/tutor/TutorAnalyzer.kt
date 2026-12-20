package com.chesstrainer.tutor

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.notation.San
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.engine.SearchLimit
import com.chesstrainer.review.GameReview
import com.chesstrainer.review.MoveReview

/**
 * One moment the tutor walks through.
 *
 * @property review the played move and its verdict.
 * @property before the position the player faced.
 * @property best the engine's line from [before], best move first.
 * @property missed the pattern in [best]: what the player could have done.
 * @property reply the opponent's best line after the played move.
 * @property punished the pattern in [reply], when the played move allowed a tactic; null otherwise.
 */
data class TutorMoment(
    val review: MoveReview,
    val before: Position,
    val best: EngineLineSan,
    val missed: MotifHit,
    val reply: EngineLineSan,
    val punished: MotifHit?,
) {
    val bestMove: Move get() = best.moves.first()
}

/** A line of moves with its SAN, starting from [start]. */
data class EngineLineSan(val start: Position, val moves: List<Move>, val san: List<String>) {
    companion object {
        /** Builds the SAN for [moves], cutting the line at the first illegal move. */
        fun of(start: Position, moves: List<Move>): EngineLineSan {
            val legal = mutableListOf<Move>()
            val san = mutableListOf<String>()
            var position = start
            for (move in moves) {
                if (!position.isLegal(move)) break
                san += San.write(position, move)
                legal += move
                position = position.play(move)
            }
            return EngineLineSan(start, legal, san)
        }
    }
}

/** Finds the key moments of a reviewed game and asks the engine for the lines that explain them. */
class TutorAnalyzer(private val engine: ChessEngine, private val limit: SearchLimit = DEFAULT_LIMIT) {

    /**
     * @param onProgress called with (done, total) after each moment.
     * @return the moments in game order; empty when the player made no notable error.
     */
    suspend fun analyse(
        game: Game,
        review: GameReview,
        userColor: Color,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): List<TutorMoment> {
        val picked = KeyMoments.pick(review, userColor)
        engine.newGame()
        return picked.mapIndexedNotNull { index, move ->
            explain(game, move).also { onProgress(index + 1, picked.size) }
        }
    }

    /** Null when no better move can be shown (the engine found no legal line). */
    private suspend fun explain(game: Game, move: MoveReview): TutorMoment? {
        val before = game.positionAt(move.ply - 1)
        val (bestMoves, bestScore) = searchLine(before, fallback = listOfNotNull(move.bestMove))
        val best = EngineLineSan.of(before, bestMoves).takeIf { it.moves.isNotEmpty() } ?: return null
        val after = before.play(move.move)
        val (replyMoves, replyScore) = searchLine(after, fallback = emptyList())
        val reply = EngineLineSan.of(after, replyMoves)
        val punished = if (reply.moves.isEmpty()) null else MotifFinder.find(after, reply.moves, replyScore)
        return TutorMoment(
            review = move,
            before = before,
            best = best,
            missed = MotifFinder.find(before, best.moves, bestScore),
            reply = reply,
            punished = punished?.takeIf { it.motif.isTactical },
        )
    }

    /** The engine's main line and score; [fallback] when the engine finds no line. */
    private suspend fun searchLine(position: Position, fallback: List<Move>): Pair<List<Move>, EngineScore?> {
        if (position.legalMoves().isEmpty()) return emptyList<Move>() to null
        val top = engine.search(position, limit).lines.firstOrNull()
        val moves = top?.moves?.take(MAX_LINE_PLIES)?.takeIf { it.isNotEmpty() } ?: fallback
        return moves to top?.score
    }

    companion object {
        /** Deep enough to see short tactics, quick enough for three moments in a few seconds. */
        val DEFAULT_LIMIT = SearchLimit(depth = 18, moveTimeMs = 1500)

        /** Longest line shown and checked for patterns. */
        const val MAX_LINE_PLIES = 10
    }
}
