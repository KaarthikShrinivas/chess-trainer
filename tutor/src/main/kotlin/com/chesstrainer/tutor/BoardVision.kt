package com.chesstrainer.tutor

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.movegen.Attacks
import com.chesstrainer.core.position.MaterialBalance
import com.chesstrainer.core.position.Position

/**
 * What a player "sees" on the board: which squares a piece attacks, which pieces are loose,
 * and whether a piece can be taken at a profit. Static checks only, no search.
 */
internal object BoardVision {

    /** Squares the piece on [from] attacks (pins ignored). Empty when the square is empty. */
    fun attacksFrom(position: Position, from: Square): List<Square> {
        val piece = position.pieceAt(from) ?: return emptyList()
        return when (piece.type) {
            PieceType.PAWN -> PAWN_CAPTURE_FILES.mapNotNull { from.offset(it, piece.color.pawnDirection) }
            PieceType.KNIGHT -> steps(from, Attacks.KNIGHT_OFFSETS)
            PieceType.KING -> steps(from, Attacks.KING_OFFSETS)
            PieceType.BISHOP -> Attacks.BISHOP_DIRECTIONS.flatMap { ray(position, from, it) }
            PieceType.ROOK -> Attacks.ROOK_DIRECTIONS.flatMap { ray(position, from, it) }
            PieceType.QUEEN -> QUEEN_DIRECTIONS.flatMap { ray(position, from, it) }
        }
    }

    /** Enemy pieces attacked by the piece on [from]. */
    fun attackedEnemies(position: Position, from: Square): List<Square> {
        val color = position.pieceAt(from)?.color ?: return emptyList()
        return attacksFrom(position, from).filter { position.pieceAt(it)?.color == color.opposite }
    }

    /** Squares of [color]'s pieces that attack [target]. */
    fun attackers(position: Position, target: Square, color: Color): List<Square> =
        position.pieces(color).map { it.first }.filter { target in attacksFrom(position, it) }

    /** Value of the cheapest [color] piece attacking [target]; null when none does. */
    fun cheapestAttacker(position: Position, target: Square, color: Color): Int? =
        attackers(position, target, color).mapNotNull { position.pieceAt(it)?.type?.let(::valueOf) }.minOrNull()

    /**
     * True when the opponent can win material by taking the piece on [square]: it is not defended,
     * or a cheaper piece attacks it. A one-capture exchange check.
     */
    fun isEnPrise(position: Position, square: Square): Boolean {
        val piece = position.pieceAt(square) ?: return false
        if (piece.type == PieceType.KING) return false
        val cheapest = cheapestAttacker(position, square, piece.color.opposite) ?: return false
        val defended = Attacks.isSquareAttacked(position, square, piece.color)
        return !defended || cheapest < valueOf(piece.type)
    }

    /**
     * True when attacking the piece on [target] with a piece worth [attackerValue] threatens to win
     * something: the target is the king, is worth more, or is left undefended.
     */
    fun isWorthAttacking(position: Position, target: Square, attackerValue: Int): Boolean {
        val piece = position.pieceAt(target) ?: return false
        return piece.type == PieceType.KING ||
            valueOf(piece.type) > attackerValue ||
            !Attacks.isSquareAttacked(position, target, piece.color)
    }

    /** Piece value with the king counted as priceless, so it always "outranks" other pieces. */
    fun valueOf(type: PieceType): Int = if (type == PieceType.KING) KING_VALUE else MaterialBalance.value(type)

    /** Material of [color] minus the opponent's, in pawns. */
    fun materialLead(position: Position, color: Color): Int =
        position.pieces().sumOf { (_, piece) -> signedValue(piece, color) }

    /** The first piece behind [square] along the ray from [from] through [square], if any. */
    fun pieceBehind(position: Position, from: Square, square: Square): Square? {
        val direction = directionBetween(from, square) ?: return null
        return ray(position, square, direction).lastOrNull()?.takeIf { position.pieceAt(it) != null }
    }

    private fun signedValue(piece: Piece, color: Color): Int {
        if (piece.type == PieceType.KING) return 0
        val value = MaterialBalance.value(piece.type)
        return if (piece.color == color) value else -value
    }

    /** Unit step from [from] towards [to] when they share a line or diagonal; null otherwise. */
    private fun directionBetween(from: Square, to: Square): Pair<Int, Int>? {
        val df = to.file - from.file
        val dr = to.rank - from.rank
        val aligned = df == 0 || dr == 0 || kotlin.math.abs(df) == kotlin.math.abs(dr)
        return if (aligned) df.sign() to dr.sign() else null
    }

    private fun Int.sign(): Int = Integer.signum(this)

    private fun steps(from: Square, offsets: List<Pair<Int, Int>>): List<Square> =
        offsets.mapNotNull { (df, dr) -> from.offset(df, dr) }

    /** Squares along a direction up to and including the first piece. */
    private fun ray(position: Position, from: Square, direction: Pair<Int, Int>): List<Square> {
        val squares = mutableListOf<Square>()
        var current = from.offset(direction.first, direction.second)
        while (current != null) {
            squares += current
            if (position.pieceAt(current) != null) break
            current = current.offset(direction.first, direction.second)
        }
        return squares
    }

    private const val KING_VALUE = 100
    private val PAWN_CAPTURE_FILES = listOf(-1, 1)
    private val QUEEN_DIRECTIONS = Attacks.ROOK_DIRECTIONS + Attacks.BISHOP_DIRECTIONS
}
