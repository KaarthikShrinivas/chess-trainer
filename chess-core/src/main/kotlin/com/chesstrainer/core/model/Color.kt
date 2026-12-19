package com.chesstrainer.core.model

/** Side to move or owner of a piece. */
enum class Color {
    WHITE,
    BLACK,
    ;

    val opposite: Color
        get() = if (this == WHITE) BLACK else WHITE

    /** Rank direction a pawn of this colour moves in: +1 for white, -1 for black. */
    val pawnDirection: Int
        get() = if (this == WHITE) 1 else -1

    /** Rank (0-based) on which this colour's pawns start. */
    val pawnStartRank: Int
        get() = if (this == WHITE) 1 else 6

    /** Rank (0-based) on which this colour's pawns promote. */
    val promotionRank: Int
        get() = if (this == WHITE) 7 else 0

    /** Rank (0-based) on which this colour's king and rooks start. */
    val backRank: Int
        get() = if (this == WHITE) 0 else 7
}
