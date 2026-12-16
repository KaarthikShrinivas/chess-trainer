package com.chesstrainer.core.model

/**
 * A move as from/to squares plus an optional promotion piece.
 * Castling is encoded as the king moving two files, as in UCI.
 */
data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
) {
    init {
        require(from != to) { "Move must change square: $from" }
        require(promotion == null || promotion in PieceType.PROMOTION_TYPES) {
            "Invalid promotion piece: $promotion"
        }
    }

    /** UCI notation, e.g. "e2e4" or "e7e8q". */
    fun toUci(): String = from.name + to.name + (promotion?.fenSymbol?.toString() ?: "")

    override fun toString(): String = toUci()

    companion object {
        private const val UCI_LENGTH = 4
        private const val UCI_PROMOTION_LENGTH = 5

        /** Parses UCI notation; null when malformed. Legality is not checked here. */
        fun parseUci(uci: String): Move? {
            if (uci.length != UCI_LENGTH && uci.length != UCI_PROMOTION_LENGTH) return null
            val from = Square.parse(uci.substring(0, 2)) ?: return null
            val to = Square.parse(uci.substring(2, 4)) ?: return null
            if (from == to) return null
            val promotion = if (uci.length == UCI_PROMOTION_LENGTH) {
                PieceType.fromSymbol(uci[4])?.takeIf { it in PieceType.PROMOTION_TYPES } ?: return null
            } else {
                null
            }
            return Move(from, to, promotion)
        }
    }
}
