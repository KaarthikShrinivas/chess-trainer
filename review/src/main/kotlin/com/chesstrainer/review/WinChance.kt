package com.chesstrainer.review

import com.chesstrainer.engine.EngineScore
import kotlin.math.exp

/**
 * Converts engine scores to winning chances and accuracy. The curves are the published ones
 * used by Lichess (fitted to real games), which match how players feel about evaluations.
 */
object WinChance {
    private const val CP_SLOPE = 0.00368208
    private const val ACCURACY_SCALE = 103.1668
    private const val ACCURACY_DECAY = 0.04354
    private const val ACCURACY_OFFSET = 3.1669

    /** Chance (0..1) that the side the score belongs to wins; mates are certain. */
    fun of(score: EngineScore): Double = when (score) {
        is EngineScore.Mate -> if (score.moves > 0) 1.0 else 0.0
        is EngineScore.Centipawns -> 1.0 / (1.0 + exp(-CP_SLOPE * score.value))
    }

    /** Accuracy (0..100) of a move that dropped the mover's winning chance from [before] to [after]. */
    fun moveAccuracy(before: Double, after: Double): Double {
        val dropPercent = ((before - after) * 100).coerceAtLeast(0.0)
        return (ACCURACY_SCALE * exp(-ACCURACY_DECAY * dropPercent) - ACCURACY_OFFSET).coerceIn(0.0, 100.0)
    }

    /**
     * Accuracy of a whole game: the average of the plain mean and the harmonic mean of the move
     * accuracies, so a few big errors pull the score down more than many small ones.
     */
    fun gameAccuracy(moveAccuracies: List<Double>): Double? {
        if (moveAccuracies.isEmpty()) return null
        val mean = moveAccuracies.average()
        val harmonic = moveAccuracies.size / moveAccuracies.sumOf { 1.0 / it.coerceAtLeast(1.0) }
        return (mean + harmonic) / 2
    }
}
