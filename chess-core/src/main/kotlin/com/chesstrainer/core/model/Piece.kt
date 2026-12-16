package com.chesstrainer.core.model

/** Kind of chess piece, with its lowercase FEN symbol and SAN letter. */
enum class PieceType(val fenSymbol: Char) {
    PAWN('p'),
    KNIGHT('n'),
    BISHOP('b'),
    ROOK('r'),
    QUEEN('q'),
    KING('k');

    /** Letter used in SAN; empty for pawns. */
    val sanLetter: String
        get() = if (this == PAWN) "" else fenSymbol.uppercase()

    companion object {
        /** Piece types a pawn may promote to. */
        val PROMOTION_TYPES: Set<PieceType> = setOf(KNIGHT, BISHOP, ROOK, QUEEN)

        /** Case-insensitive lookup by FEN symbol; null when the symbol is unknown. */
        fun fromSymbol(symbol: Char): PieceType? =
            entries.firstOrNull { it.fenSymbol == symbol.lowercaseChar() }
    }
}

/** A piece of a given colour. */
data class Piece(val color: Color, val type: PieceType) {

    /** FEN character: uppercase for white, lowercase for black. */
    val fenChar: Char
        get() = if (color == Color.WHITE) type.fenSymbol.uppercaseChar() else type.fenSymbol

    companion object {
        /** Parses a FEN piece character; null when it is not a piece. */
        fun fromFenChar(char: Char): Piece? {
            val type = PieceType.fromSymbol(char) ?: return null
            val color = if (char.isUpperCase()) Color.WHITE else Color.BLACK
            return Piece(color, type)
        }
    }
}
