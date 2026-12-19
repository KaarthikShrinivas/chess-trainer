package com.chesstrainer.bots

/**
 * Knobs that weaken the engine to a target level.
 *
 * @property depth engine search depth.
 * @property candidates how many top moves the engine reports (MultiPV).
 * @property temperatureCp how far below the best move (in centipawns) a bot still happily plays.
 *   Higher means more mistakes.
 * @property randomMoveChance chance of ignoring the engine and playing any legal move.
 */
data class BotStrength(
    val depth: Int,
    val candidates: Int,
    val temperatureCp: Double,
    val randomMoveChance: Double,
) {
    init {
        require(depth >= 1) { "depth must be >= 1" }
        require(candidates >= 1) { "candidates must be >= 1" }
        require(temperatureCp > 0) { "temperatureCp must be > 0" }
        require(randomMoveChance in 0.0..1.0) { "randomMoveChance must be in 0..1" }
    }

}
