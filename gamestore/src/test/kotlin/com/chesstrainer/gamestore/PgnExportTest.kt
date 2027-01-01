package com.chesstrainer.gamestore

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.notation.Pgn
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PgnExportTest {

    private var now = 1_000L
    private val store = GameStore(Files.createTempDirectory("export").toFile()) { now++ }

    private fun save(opponent: String, vararg moves: String) {
        val game = moves.fold(Game.new()) { game, san -> game.playSan(san)!! }
        store.save(game, GameInfo("You", opponent, Color.WHITE), "Abandoned")
    }

    @Test
    fun exportedTextReadsBackAsTheSameGames() {
        save("Dax", "e4", "e5", "Nf3")
        save("No moves")
        save("Say \"hi\"", "d4", "d5")

        val parsed = Pgn.parse(store.list().toPgnText())

        assertTrue(parsed.errors.isEmpty())
        assertEquals(listOf("Say \"hi\"", "No moves", "Dax"), parsed.games.map { it.tags["Black"] })
        val moves = listOf(listOf("d4", "d5"), emptyList(), listOf("e4", "e5", "Nf3"))
        assertEquals(moves, parsed.games.map { it.sanMoves })
    }

    @Test
    fun noGamesGiveEmptyText() = assertEquals("", emptyList<StoredGame>().toPgnText())
}
