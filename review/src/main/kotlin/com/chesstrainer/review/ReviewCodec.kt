package com.chesstrainer.review

import com.chesstrainer.core.model.Move
import com.chesstrainer.engine.EngineScore

/**
 * Saves the engine evaluations of a game as compact text. Only raw evaluations are stored;
 * classes and accuracy are rebuilt on load, so rule tweaks apply to old reviews too.
 */
object ReviewCodec {
    private const val HEADER = "chess-trainer-review v2"

    /** Older reviews: same lines without the second-best move. Still read, so nothing is re-analysed. */
    private const val HEADER_V1 = "chess-trainer-review v1"
    private const val NONE = "-"

    fun encode(evals: List<PositionEval>): String = buildString {
        appendLine(HEADER)
        evals.forEach { eval ->
            append(encodeScore(eval.score)).append('\t')
            append(eval.best?.toUci() ?: NONE).append('\t')
            append(eval.secondScore?.let(::encodeScore) ?: NONE).append('\t')
            appendLine(eval.secondBest?.toUci() ?: NONE)
        }
    }

    /** Parses [text]; null when it is not a valid review or does not have [expectedPositions] lines. */
    fun decode(text: String, expectedPositions: Int): List<PositionEval>? {
        val lines = text.lines().filter { it.isNotBlank() }
        val columns = when (lines.firstOrNull()) {
            HEADER -> V2_COLUMNS
            HEADER_V1 -> V1_COLUMNS
            else -> return null
        }
        val evals = lines.drop(1).map { decodeLine(it, columns) ?: return null }
        return evals.takeIf { it.size == expectedPositions }
    }

    /** Parses the evaluations of an interrupted analysis: at most [maxPositions]; empty when unreadable. */
    fun decodePartial(text: String, maxPositions: Int): List<PositionEval> {
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.firstOrNull() != HEADER) return emptyList()
        return lines.drop(1).take(maxPositions).map { decodeLine(it, V2_COLUMNS) ?: return emptyList() }
    }

    private const val V1_COLUMNS = 3
    private const val V2_COLUMNS = 4

    private fun decodeLine(line: String, columns: Int): PositionEval? {
        val parts = line.split('\t')
        if (parts.size != columns) return null
        val score = decodeScore(parts[0]) ?: return null
        val best = decodeMove(parts[1]) ?: return null
        val second = if (parts[2] == NONE) null else decodeScore(parts[2]) ?: return null
        val secondBest = if (columns == V2_COLUMNS) decodeMove(parts[3]) ?: return null else Decoded(null)
        return PositionEval(score, best.move, second, secondBest.move)
    }

    /** Wraps a decoded optional move, so "no move" and "unreadable" can be told apart. */
    private class Decoded(val move: Move?)

    private fun decodeMove(text: String): Decoded? =
        if (text == NONE) Decoded(null) else Move.parseUci(text)?.let(::Decoded)

    private fun encodeScore(score: EngineScore): String = score.toText()

    private fun decodeScore(text: String): EngineScore? = EngineScore.parse(text)
}
