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

    companion object {
        /** Strength bands, weakest first. A rating uses the first band whose ceiling it does not exceed. */
        private val BANDS: List<Pair<Int, BotStrength>> = listOf(
            400 to BotStrength(depth = 1, candidates = 8, temperatureCp = 300.0, randomMoveChance = 0.35),
            700 to BotStrength(depth = 2, candidates = 6, temperatureCp = 200.0, randomMoveChance = 0.20),
            1000 to BotStrength(depth = 4, candidates = 5, temperatureCp = 120.0, randomMoveChance = 0.10),
            1300 to BotStrength(depth = 6, candidates = 4, temperatureCp = 70.0, randomMoveChance = 0.05),
            1600 to BotStrength(depth = 8, candidates = 4, temperatureCp = 40.0, randomMoveChance = 0.02),
            1900 to BotStrength(depth = 10, candidates = 3, temperatureCp = 25.0, randomMoveChance = 0.01),
            2200 to BotStrength(depth = 12, candidates = 3, temperatureCp = 12.0, randomMoveChance = 0.0),
            2500 to BotStrength(depth = 15, candidates = 2, temperatureCp = 6.0, randomMoveChance = 0.0),
        )
        private val STRONGEST = BotStrength(depth = 18, candidates = 1, temperatureCp = 1.0, randomMoveChance = 0.0)

        fun forRating(rating: Int): BotStrength = BANDS.firstOrNull { rating <= it.first }?.second ?: STRONGEST
    }
}
