package com.chesstrainer.review

import com.chesstrainer.engine.EngineScore
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Converts engine scores to winning chances and accuracy. The curves are the published ones
 * used by Lichess (fitted to real games), which match how players feel about evaluations.
 */
object WinChance {
    private const val PERCENT = 100.0
    private const val CP_SLOPE = 0.00368208
    private const val ACCURACY_SCALE = 103.1668
    private const val ACCURACY_DECAY = 0.04354
    private const val ACCURACY_OFFSET = 3.1669

    /** Lichess adds this to every move: analysis is never perfect, so tiny drops are forgiven. */
    private const val UNCERTAINTY_BONUS = 1.0

    /** A forced mate counts like a huge but finite advantage: mate in 1 = 20 pawns, mate in 10+ = 11. */
    private const val MATE_BASE_CP = 2100
    private const val MATE_STEP_CP = 100
    private const val MATE_MAX_STEPS = 10

    /** Volatility weights for game accuracy (Lichess): calm stretches count less than sharp ones. */
    private const val MIN_WEIGHT = 0.5
    private const val MAX_WEIGHT = 12.0
    private const val MIN_WINDOW = 2
    private const val MAX_WINDOW = 8
    private const val MOVES_PER_WINDOW_STEP = 10

    /**
     * Chance (0..1) that the side the score belongs to wins. Mate(0) means that side is checkmated.
     * Other mates map to a large centipawn value first, so a slower mate is not "worse" than a
     * faster one by a whole result, matching how Lichess scores them.
     */
    fun of(score: EngineScore): Double = when (score) {
        is EngineScore.Mate -> if (score.moves == 0) 0.0 else ofCentipawns(mateAsCentipawns(score.moves))
        is EngineScore.Centipawns -> ofCentipawns(score.value)
    }

    private fun ofCentipawns(cp: Int): Double = 1.0 / (1.0 + exp(-CP_SLOPE * cp))

    private fun mateAsCentipawns(moves: Int): Int {
        val magnitude = MATE_BASE_CP - MATE_STEP_CP * minOf(MATE_MAX_STEPS, abs(moves))
        return if (moves > 0) magnitude else -magnitude
    }

    /** Accuracy (0..100) of a move that dropped the mover's winning chance from [before] to [after]. */
    fun moveAccuracy(before: Double, after: Double): Double {
        val dropPercent = ((before - after) * PERCENT).coerceAtLeast(0.0)
        val raw = ACCURACY_SCALE * exp(-ACCURACY_DECAY * dropPercent) - ACCURACY_OFFSET + UNCERTAINTY_BONUS
        return raw.coerceIn(0.0, PERCENT)
    }

    /**
     * Accuracy of a whole game, as Lichess computes it: the average of a volatility-weighted mean
     * (moves in sharp positions count more) and the harmonic mean (a few big errors pull the
     * score down more than many small ones). [weights] defaults to equal weights.
     */
    fun gameAccuracy(moveAccuracies: List<Double>, weights: List<Double> = moveAccuracies.map { 1.0 }): Double? {
        if (moveAccuracies.isEmpty()) return null
        require(weights.size == moveAccuracies.size) { "one weight per move" }
        val weighted = moveAccuracies.zip(weights).sumOf { (accuracy, weight) -> accuracy * weight } / weights.sum()
        val harmonic = moveAccuracies.size / moveAccuracies.sumOf { 1.0 / it.coerceAtLeast(1.0) }
        return (weighted + harmonic) / 2
    }

    /**
     * One weight per move: the spread (standard deviation, in percent) of White's winning chance
     * over a short window of positions around it, clamped to [MIN_WEIGHT]..[MAX_WEIGHT].
     * [whiteWins] holds one value per position, start position first (moves + 1 values).
     */
    fun volatilityWeights(whiteWins: List<Double>): List<Double> {
        val moves = whiteWins.size - 1
        if (moves <= 0) return emptyList()
        val percents = whiteWins.map { it * 100 }
        val window = (moves / MOVES_PER_WINDOW_STEP).coerceIn(MIN_WINDOW, MAX_WINDOW).coerceAtMost(percents.size)
        val slides = percents.windowed(window)
        val windows = List((moves - slides.size).coerceAtLeast(0)) { slides.first() } + slides
        return windows.take(moves).map { standardDeviation(it).coerceIn(MIN_WEIGHT, MAX_WEIGHT) }
    }

    private fun standardDeviation(values: List<Double>): Double {
        val mean = values.average()
        return sqrt(values.sumOf { (it - mean) * (it - mean) } / values.size)
    }
}
