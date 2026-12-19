package com.chesstrainer.review

import com.chesstrainer.core.model.Move
import com.chesstrainer.engine.EngineScore

/**
 * Engine verdict on one position, from the point of view of the side to move.
 *
 * @property score evaluation; Mate(0) means the side to move is checkmated.
 * @property best engine's best move; null when the game is over in this position.
 * @property secondScore score of the second-best move, when there is one.
 * @property secondBest the second-best move itself, so a played second-best move can be scored
 *   from the same search as the best move (null in reviews saved before it was recorded).
 */
data class PositionEval(
    val score: EngineScore,
    val best: Move? = null,
    val secondScore: EngineScore? = null,
    val secondBest: Move? = null,
) {
    /** Winning chance (0..1) of the side to move. */
    val winChance: Double get() = WinChance.of(score)

    companion object {
        val CHECKMATED = PositionEval(EngineScore.Mate(0))
        val DRAWN = PositionEval(EngineScore.Centipawns(0))
    }
}
