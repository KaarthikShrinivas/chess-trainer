package com.chesstrainer.core.position

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.PieceType

/**
 * Pieces each side has captured and who is ahead on material, worked out from one position.
 *
 * Captured pieces are those missing compared with a full set. A promoted piece (a second queen,
 * say) counts as the pawn it came from, so promotions never show as captures.
 *
 * @property whiteLead points White is ahead (pawn 1, knight and bishop 3, rook 5, queen 9);
 *   negative when Black is ahead.
 */
data class MaterialBalance(
    val capturedByWhite: List<PieceType>,
    val capturedByBlack: List<PieceType>,
    val whiteLead: Int,
) {
    /** Opponent pieces [color] has taken, weakest first. */
    fun capturedBy(color: Color): List<PieceType> = if (color == Color.WHITE) capturedByWhite else capturedByBlack

    /** Points [color] is ahead; zero or negative when not ahead. */
    fun leadFor(color: Color): Int = if (color == Color.WHITE) whiteLead else -whiteLead

    companion object {
        private val START_COUNTS: Map<PieceType, Int> = mapOf(
            PieceType.PAWN to 8,
            PieceType.KNIGHT to 2,
            PieceType.BISHOP to 2,
            PieceType.ROOK to 2,
            PieceType.QUEEN to 1,
        )

        private const val PAWN_POINTS = 1
        private const val MINOR_POINTS = 3
        private const val ROOK_POINTS = 5
        private const val QUEEN_POINTS = 9

        /** Usual point values; the king has none. */
        fun value(type: PieceType): Int = when (type) {
            PieceType.PAWN -> PAWN_POINTS
            PieceType.KNIGHT, PieceType.BISHOP -> MINOR_POINTS
            PieceType.ROOK -> ROOK_POINTS
            PieceType.QUEEN -> QUEEN_POINTS
            PieceType.KING -> 0
        }

        fun of(position: Position): MaterialBalance {
            val white = countsFor(position, Color.WHITE)
            val black = countsFor(position, Color.BLACK)
            return MaterialBalance(
                capturedByWhite = missing(black),
                capturedByBlack = missing(white),
                whiteLead = points(white) - points(black),
            )
        }

        private fun countsFor(position: Position, color: Color): Map<PieceType, Int> =
            position.pieces(color).groupingBy { it.second.type }.eachCount()

        private fun points(counts: Map<PieceType, Int>): Int = counts.entries.sumOf { (type, n) -> value(type) * n }

        /** Missing pieces of one side, weakest first, with promoted extras charged to pawns. */
        private fun missing(counts: Map<PieceType, Int>): List<PieceType> {
            val promotedExtras = START_COUNTS.entries
                .filter { it.key != PieceType.PAWN }
                .sumOf { (type, start) -> ((counts[type] ?: 0) - start).coerceAtLeast(0) }
            return START_COUNTS.flatMap { (type, start) ->
                val onBoard = counts[type] ?: 0
                val gone = if (type == PieceType.PAWN) start - onBoard - promotedExtras else start - onBoard
                List(gone.coerceAtLeast(0)) { type }
            }
        }
    }
}
