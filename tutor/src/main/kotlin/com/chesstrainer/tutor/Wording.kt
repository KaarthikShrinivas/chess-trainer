package com.chesstrainer.tutor

import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position

/** Small text helpers shared by the coach's scripts. */
internal object Wording {

    /** "knight on f3"; just the square name when it is empty; "piece" when there is no square. */
    fun describe(square: Square?, position: Position): String {
        square ?: return "piece"
        val piece = position.pieceAt(square) ?: return square.name
        return "${piece.type.name.lowercase()} on ${square.name}"
    }

    /** "knight", or "piece" when the square is empty. */
    fun pieceName(square: Square, position: Position): String =
        position.pieceAt(square)?.type?.name?.lowercase() ?: "piece"

    /** Position after the first [plies] moves of [line]. */
    fun linePosition(line: EngineLineSan, plies: Int): Position =
        line.moves.take(plies).fold(line.start) { position, move -> position.play(move) }

    /** "Nxe5", or "Bxf7+ Kf8, then Bg5" when the pattern comes later in the line. */
    fun movesUpTo(line: EngineLineSan, index: Int): String {
        val key = line.san.getOrNull(index) ?: return line.san.firstOrNull().orEmpty()
        return if (index == 0) key else "${line.san.take(index).joinToString(" ")}, then $key"
    }

    fun joined(parts: List<String>): String = when (parts.size) {
        0 -> "pieces"
        1 -> parts.first()
        else -> parts.dropLast(1).joinToString(", ") + " and " + parts.last()
    }

    fun mateText(mateIn: Int?): String = mateIn?.let { " in $it" }.orEmpty()

    fun pawns(count: Int): String = if (count == 1) "a pawn" else "$count pawns of material"

    fun line(line: EngineLineSan): String = line.san.joinToString(" ")
}
