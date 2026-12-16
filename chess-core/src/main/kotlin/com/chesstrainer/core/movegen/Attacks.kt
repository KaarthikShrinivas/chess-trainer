package com.chesstrainer.core.movegen

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position

/** Direction tables and square-attack detection. */
object Attacks {

    val KNIGHT_OFFSETS = listOf(1 to 2, 2 to 1, 2 to -1, 1 to -2, -1 to -2, -2 to -1, -2 to 1, -1 to 2)
    val KING_OFFSETS = listOf(1 to 0, 1 to 1, 0 to 1, -1 to 1, -1 to 0, -1 to -1, 0 to -1, 1 to -1)
    val ROOK_DIRECTIONS = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
    val BISHOP_DIRECTIONS = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)

    /** True when any piece of [attacker] attacks [target]. */
    fun isSquareAttacked(position: Position, target: Square, attacker: Color): Boolean =
        attackedByPawn(position, target, attacker) ||
            attackedByStepper(position, target, attacker, PieceType.KNIGHT, KNIGHT_OFFSETS) ||
            attackedByStepper(position, target, attacker, PieceType.KING, KING_OFFSETS) ||
            attackedBySlider(position, target, attacker, ROOK_DIRECTIONS, PieceType.ROOK) ||
            attackedBySlider(position, target, attacker, BISHOP_DIRECTIONS, PieceType.BISHOP)

    private fun attackedByPawn(position: Position, target: Square, attacker: Color): Boolean {
        val pawn = Piece(attacker, PieceType.PAWN)
        val rankBehind = -attacker.pawnDirection
        return listOf(-1, 1).any { fileDelta ->
            target.offset(fileDelta, rankBehind)?.let { position.pieceAt(it) == pawn } ?: false
        }
    }

    private fun attackedByStepper(
        position: Position,
        target: Square,
        attacker: Color,
        type: PieceType,
        offsets: List<Pair<Int, Int>>,
    ): Boolean {
        val piece = Piece(attacker, type)
        return offsets.any { (df, dr) -> target.offset(df, dr)?.let { position.pieceAt(it) == piece } ?: false }
    }

    private fun attackedBySlider(
        position: Position,
        target: Square,
        attacker: Color,
        directions: List<Pair<Int, Int>>,
        sliderType: PieceType,
    ): Boolean = directions.any { (df, dr) ->
        val blocker = firstPieceOnRay(position, target, df, dr)
        blocker != null && blocker.color == attacker &&
            (blocker.type == sliderType || blocker.type == PieceType.QUEEN)
    }

    private fun firstPieceOnRay(position: Position, from: Square, df: Int, dr: Int): Piece? {
        var current = from.offset(df, dr)
        while (current != null) {
            position.pieceAt(current)?.let { return it }
            current = current.offset(df, dr)
        }
        return null
    }
}
