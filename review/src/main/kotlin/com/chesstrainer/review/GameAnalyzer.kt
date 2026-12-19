package com.chesstrainer.review

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameStatus
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.SearchLimit

/**
 * How deep to analyse each position. Both limits apply; whichever is reached first ends the
 * search, so long games on slow phones still finish in reasonable time.
 * Depth 16 agreed with a depth-18 reference on 75% of move verdicts in tests, against 66% for
 * the earlier depth 14, at roughly twice the time.
 */
data class AnalysisSettings(val depth: Int = 16, val maxMillisPerPosition: Long = 1_500) {
    init {
        require(depth in 1..SearchLimit.MAX_DEPTH) { "depth out of range" }
        require(maxMillisPerPosition > 0) { "maxMillisPerPosition must be positive" }
    }
}

/** Runs the engine over every position of a game. */
class GameAnalyzer(private val engine: ChessEngine, private val settings: AnalysisSettings = AnalysisSettings()) {

    /**
     * Evaluates the start position and the position after every move.
     * [onProgress] gets (positions done, total). Cancellable between and during searches.
     */
    suspend fun evaluate(game: Game, onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }): List<PositionEval> {
        val total = game.ply + 1
        engine.newGame()
        return (0 until total).map { index ->
            val isFinal = index == game.ply
            evaluatePosition(game.positionAt(index), finalStatus = if (isFinal) game.status else null)
                .also { onProgress(index + 1, total) }
        }
    }

    private suspend fun evaluatePosition(position: Position, finalStatus: GameStatus?): PositionEval {
        val legalMoveCount = position.legalMoves().size
        if (legalMoveCount == 0) {
            return if (position.isInCheck()) PositionEval.CHECKMATED else PositionEval.DRAWN
        }
        if (finalStatus in RULE_DRAWS) return PositionEval.DRAWN
        val candidates = minOf(MAX_CANDIDATES, legalMoveCount)
        val limit = SearchLimit(
            depth = settings.depth,
            moveTimeMs = settings.maxMillisPerPosition,
            multiPv = candidates,
        )
        val lines = engine.search(position, limit).lines
        val best = lines.firstOrNull() ?: return PositionEval.DRAWN
        val second = lines.getOrNull(1)
        return PositionEval(
            score = best.score,
            best = best.firstMove,
            secondScore = second?.score,
            secondBest = second?.firstMove,
        )
    }

    private companion object {
        /** Best and second-best lines: the gap between them identifies "Great" (only) moves. */
        const val MAX_CANDIDATES = 2

        /** Final positions that are drawn by rule whatever the engine thinks of them. */
        val RULE_DRAWS = setOf(
            GameStatus.INSUFFICIENT_MATERIAL,
            GameStatus.FIFTY_MOVE_RULE,
            GameStatus.THREEFOLD_REPETITION,
        )
    }
}
