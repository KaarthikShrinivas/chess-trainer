package com.chesstrainer.core.model

/**
 * A board square. Index 0 is a1, 7 is h1, 56 is a8, 63 is h8.
 */
@JvmInline
value class Square(val index: Int) {

    init {
        require(index in 0 until BOARD_SIZE) { "Square index out of range: $index" }
    }

    /** File 0..7 (a..h). */
    val file: Int
        get() = index % SIDE

    /** Rank 0..7 (1..8). */
    val rank: Int
        get() = index / SIDE

    /** Algebraic name, e.g. "e4". */
    val name: String
        get() = "${'a' + file}${rank + 1}"

    /** True for dark squares (a1 is dark). */
    val isDark: Boolean
        get() = (file + rank) % 2 == 0

    /** Square shifted by the given file and rank deltas; null when it leaves the board. */
    fun offset(fileDelta: Int, rankDelta: Int): Square? {
        val newFile = file + fileDelta
        val newRank = rank + rankDelta
        return if (isOnBoard(newFile, newRank)) Square(newRank * SIDE + newFile) else null
    }

    override fun toString(): String = name

    companion object {
        /** Files per rank and ranks per file. */
        const val SIDE = 8
        const val BOARD_SIZE = SIDE * SIDE

        /** Rank index of the first and last rank (rank 1 and rank 8). */
        const val FIRST_RANK = 0
        const val LAST_RANK = SIDE - 1

        val ALL: List<Square> = (0 until BOARD_SIZE).map(::Square)

        fun of(file: Int, rank: Int): Square {
            require(isOnBoard(file, rank)) { "File/rank out of range: $file/$rank" }
            return Square(rank * SIDE + file)
        }

        /** Parses an algebraic name like "e4"; null when invalid. */
        fun parse(name: String): Square? {
            if (name.length != 2) return null
            val file = name[0] - 'a'
            val rank = name[1] - '1'
            return if (isOnBoard(file, rank)) Square(rank * SIDE + file) else null
        }

        private fun isOnBoard(file: Int, rank: Int): Boolean = file in 0 until SIDE && rank in 0 until SIDE
    }
}
