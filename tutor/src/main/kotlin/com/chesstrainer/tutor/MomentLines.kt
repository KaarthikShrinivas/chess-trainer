package com.chesstrainer.tutor

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.engine.EngineScore

/** An engine line with its score from the side to move's view; empty when there is none. */
data class ScoredLine(val moves: List<Move>, val score: EngineScore?) {
    companion object {
        val NONE = ScoredLine(emptyList(), null)
    }
}

/**
 * The raw engine work behind one key moment. Only this is saved: the patterns, plans and the
 * coach's words are rebuilt from it on load, so better coaching applies to old sessions too.
 *
 * @property ply the played move's ply (1-based).
 * @property best the engine's line from the position the player faced.
 * @property reply the opponent's best line after the played move.
 * @property threat what the opponent would play if it were their move in that position.
 */
data class MomentLines(val ply: Int, val best: ScoredLine, val reply: ScoredLine, val threat: ScoredLine)

/** A saved tutor session: whose moves were coached and the engine lines of each moment. */
data class TutorSession(val userColor: Color, val moments: List<MomentLines>)

/** Compact text form of a [TutorSession], stored next to the game. */
object TutorCodec {
    private const val HEADER = "chess-trainer-tutor v1"
    private const val NONE = "-"
    private const val COLUMNS = 7

    fun encode(session: TutorSession): String = buildString {
        appendLine(HEADER)
        appendLine(session.userColor.name)
        session.moments.forEach { moment ->
            val columns = listOf(moment.ply.toString()) +
                encodeLine(moment.best) + encodeLine(moment.reply) + encodeLine(moment.threat)
            appendLine(columns.joinToString("\t"))
        }
    }

    /** Parses [text]; null when it is not a valid saved session. */
    fun decode(text: String): TutorSession? {
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.firstOrNull() != HEADER) return null
        val color = Color.entries.firstOrNull { it.name == lines.getOrNull(1) } ?: return null
        val moments = lines.drop(2).map { decodeMoment(it) ?: return null }
        return TutorSession(color, moments)
    }

    private fun encodeLine(line: ScoredLine): List<String> = listOf(
        line.moves.joinToString(" ") { it.toUci() }.ifEmpty { NONE },
        line.score?.toText() ?: NONE,
    )

    /** Columns: ply, then (moves, score) for the best, reply and threat lines. */
    private fun decodeMoment(text: String): MomentLines? {
        val parts = text.split('\t')
        if (parts.size != COLUMNS) return null
        val ply = parts.first().toIntOrNull()?.takeIf { it > 0 } ?: return null
        val lines = parts.drop(1).chunked(2).map { (moves, score) -> decodeLine(moves, score) ?: return null }
        val (best, reply, threat) = lines
        return MomentLines(ply, best, reply, threat)
    }

    private fun decodeLine(moves: String, score: String): ScoredLine? {
        val parsedMoves = if (moves == NONE) emptyList() else moves.split(' ').map { Move.parseUci(it) ?: return null }
        val parsedScore = if (score == NONE) null else EngineScore.parse(score) ?: return null
        return ScoredLine(parsedMoves, parsedScore)
    }
}
