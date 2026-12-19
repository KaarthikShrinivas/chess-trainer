package com.chesstrainer.review

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.position.Position

/** A named opening, e.g. ECO "C65", "Ruy Lopez: Berlin Defense". */
data class Opening(val eco: String, val name: String)

/**
 * Known opening positions with their names, from the Lichess chess-openings data set (CC0).
 * A move that reaches a known position is a book move.
 */
class OpeningBook private constructor(private val byPosition: Map<String, Opening>) {

    val size: Int get() = byPosition.size

    fun lookup(position: Position): Opening? = byPosition[keyOf(position)]

    companion object {
        /**
         * Absolute path: a path relative to this class would break in release builds, where R8
         * moves and renames classes but leaves resource files where they are.
         */
        private const val COLUMNS = 3
        private const val RESOURCE = "/com/chesstrainer/review/openings.tsv"

        /** Loads the bundled data set. Takes a moment: call it off the main thread, once. */
        fun loadBundled(): OpeningBook {
            val stream = OpeningBook::class.java.getResourceAsStream(RESOURCE)
                ?: error("Missing resource $RESOURCE")
            return stream.bufferedReader().useLines { parse(it) }
        }

        /** Parses "eco<TAB>name<TAB>pgn" lines (a header line is skipped); bad lines are ignored. */
        fun parse(lines: Sequence<String>): OpeningBook {
            val map = HashMap<String, Opening>()
            lines.drop(1).forEach { line ->
                val (eco, name, moves) = line.split('\t').takeIf { it.size >= COLUMNS } ?: return@forEach
                val position = replay(moves) ?: return@forEach
                // When several lines reach the same position, the last one listed wins.
                map[keyOf(position)] = Opening(eco, name)
            }
            return OpeningBook(map)
        }

        private fun replay(pgnMoves: String): Position? {
            var game = Game.new()
            pgnMoves.split(' ')
                .filter { it.isNotBlank() && !it.first().isDigit() }
                .forEach { san -> game = game.playSan(san) ?: return null }
            return game.position
        }

        /** Same position regardless of move counters. */
        private fun keyOf(position: Position): String = position.repetitionKey
    }
}
