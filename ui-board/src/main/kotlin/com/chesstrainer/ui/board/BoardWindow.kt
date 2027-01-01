package com.chesstrainer.ui.board

import com.chesstrainer.core.model.Square

/**
 * A rectangular part of the board: [files] x [ranks] squares whose lowest corner is file [firstFile]
 * and rank [firstRank] (both 0-based).
 */
data class BoardWindow(val firstFile: Int, val firstRank: Int, val files: Int, val ranks: Int) {
    init {
        require(files in 1..Square.SIDE && ranks in 1..Square.SIDE) { "Window must be 1..8 squares a side" }
        require(firstFile in 0..Square.SIDE - files) { "Window leaves the board: file $firstFile + $files" }
        require(firstRank in 0..Square.SIDE - ranks) { "Window leaves the board: rank $firstRank + $ranks" }
    }

    operator fun contains(square: Square): Boolean =
        square.file in firstFile until firstFile + files && square.rank in firstRank until firstRank + ranks

    companion object {
        val FULL = BoardWindow(0, 0, Square.SIDE, Square.SIDE)

        /**
         * The smallest window of at least [minFiles] x [minRanks] that holds every square in [focus],
         * with the focus as central as the board's edges allow. An empty [focus] gives the whole board.
         */
        fun around(focus: Collection<Square>, minFiles: Int, minRanks: Int): BoardWindow {
            if (focus.isEmpty()) return FULL
            val (firstFile, files) = span(focus.map { it.file }, minFiles)
            val (firstRank, ranks) = span(focus.map { it.rank }, minRanks)
            return BoardWindow(firstFile, firstRank, files, ranks)
        }

        /** First index and length of a run of at least [minLength] that covers [values], centred on them. */
        private fun span(values: List<Int>, minLength: Int): Pair<Int, Int> {
            val low = values.min()
            val high = values.max()
            val length = (high - low + 1).coerceAtLeast(minLength).coerceAtMost(Square.SIDE)
            val spare = length - (high - low + 1)
            return (low - spare / 2).coerceIn(0, Square.SIDE - length) to length
        }
    }
}
