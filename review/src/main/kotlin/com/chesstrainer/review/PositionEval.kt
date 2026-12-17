package com.chesstrainer.review

import com.chesstrainer.core.model.Move
import com.chesstrainer.engine.EngineScore

/**
 * Engine verdict on one position, from the point of view of the side to move.
 *
 * @property score evaluation; Mate(0) means the side to move is checkmated.
 * @property best engine's best move; null when the game is over in this position.
 * @property secondScore score of the second-best move, when there is one.
 */
data class PositionEval(
    val score: EngineScore,
    val best: Move? = null,
    val secondScore: EngineScore? = null,
) {
    /** Winning chance (0..1) of the side to move. */
    val winChance: Double get() = WinChance.of(score)

    companion object {
        val CHECKMATED = PositionEval(EngineScore.Mate(0))
        val DRAWN = PositionEval(EngineScore.Centipawns(0))
    }
}
