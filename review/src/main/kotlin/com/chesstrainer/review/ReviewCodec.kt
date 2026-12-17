package com.chesstrainer.review

import com.chesstrainer.core.model.Move
import com.chesstrainer.engine.EngineScore

/**
 * Saves the engine evaluations of a game as compact text. Only raw evaluations are stored;
 * classes and accuracy are rebuilt on load, so rule tweaks apply to old reviews too.
 */
object ReviewCodec {
    private const val HEADER = "chess-trainer-review v1"
    private const val NONE = "-"

    fun encode(evals: List<PositionEval>): String = buildString {
        appendLine(HEADER)
        evals.forEach { eval ->
            append(encodeScore(eval.score)).append('\t')
            append(eval.best?.toUci() ?: NONE).append('\t')
            appendLine(eval.secondScore?.let(::encodeScore) ?: NONE)
        }
    }

    /** Parses [text]; null when it is not a valid review or does not have [expectedPositions] lines. */
    fun decode(text: String, expectedPositions: Int): List<PositionEval>? {
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.firstOrNull() != HEADER) return null
        val evals = lines.drop(1).map { decodeLine(it) ?: return null }
        return evals.takeIf { it.size == expectedPositions }
    }

    private fun decodeLine(line: String): PositionEval? {
        val parts = line.split('\t')
        if (parts.size != 3) return null
        val score = decodeScore(parts[0]) ?: return null
        val best = if (parts[1] == NONE) null else Move.parseUci(parts[1]) ?: return null
        val second = if (parts[2] == NONE) null else decodeScore(parts[2]) ?: return null
        return PositionEval(score, best, second)
    }

    private fun encodeScore(score: EngineScore): String = when (score) {
        is EngineScore.Centipawns -> "cp:${score.value}"
        is EngineScore.Mate -> "mate:${score.moves}"
    }

    private fun decodeScore(text: String): EngineScore? {
        val value = text.substringAfter(':').toIntOrNull() ?: return null
        return when (text.substringBefore(':')) {
            "cp" -> EngineScore.Centipawns(value)
            "mate" -> EngineScore.Mate(value)
            else -> null
        }
    }
}
