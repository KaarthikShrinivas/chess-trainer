package com.chesstrainer.core.model

/** Which castling moves are still allowed. */
data class CastlingRights(
    val whiteKingSide: Boolean,
    val whiteQueenSide: Boolean,
    val blackKingSide: Boolean,
    val blackQueenSide: Boolean,
) {
    fun kingSide(color: Color): Boolean = if (color == Color.WHITE) whiteKingSide else blackKingSide

    fun queenSide(color: Color): Boolean = if (color == Color.WHITE) whiteQueenSide else blackQueenSide

    /** Removes both rights of one colour. */
    fun withoutColor(color: Color): CastlingRights =
        if (color == Color.WHITE) {
            copy(whiteKingSide = false, whiteQueenSide = false)
        } else {
            copy(blackKingSide = false, blackQueenSide = false)
        }

    /** Removes the right tied to a rook's home corner, if [square] is one. */
    fun withoutRookCorner(square: Square): CastlingRights = when (square) {
        WHITE_KING_ROOK -> copy(whiteKingSide = false)
        WHITE_QUEEN_ROOK -> copy(whiteQueenSide = false)
        BLACK_KING_ROOK -> copy(blackKingSide = false)
        BLACK_QUEEN_ROOK -> copy(blackQueenSide = false)
        else -> this
    }

    fun toFen(): String {
        val text = buildString {
            if (whiteKingSide) append('K')
            if (whiteQueenSide) append('Q')
            if (blackKingSide) append('k')
            if (blackQueenSide) append('q')
        }
        return text.ifEmpty { "-" }
    }

    companion object {
        val ALL = CastlingRights(true, true, true, true)
        val NONE = CastlingRights(false, false, false, false)

        private val WHITE_KING_ROOK = Square.of(7, 0)
        private val WHITE_QUEEN_ROOK = Square.of(0, 0)
        private val BLACK_KING_ROOK = Square.of(7, 7)
        private val BLACK_QUEEN_ROOK = Square.of(0, 7)

        /** Parses the FEN castling field; null when malformed. */
        fun fromFen(field: String): CastlingRights? {
            if (field == "-") return NONE
            if (field.isEmpty() || field.any { it !in "KQkq" } || field.toSet().size != field.length) return null
            return CastlingRights(
                whiteKingSide = 'K' in field,
                whiteQueenSide = 'Q' in field,
                blackKingSide = 'k' in field,
                blackQueenSide = 'q' in field,
            )
        }
    }
}
