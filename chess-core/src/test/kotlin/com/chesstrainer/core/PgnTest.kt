package com.chesstrainer.core

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.game.GameStatus
import com.chesstrainer.core.notation.Pgn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PgnTest {

    @Test
    fun headersAreReadWithoutReplayingMoves() {
        val tags = Pgn.parseHeaders("\n[White \"Ann\"]\n[Result \"1-0\"]\n\n1. e4 zz9 1-0") // bad move is never parsed
        assertEquals(mapOf("White" to "Ann", "Result" to "1-0"), tags)
    }

    @Test
    fun toGameKeepsResultsThatMovesAloneDontShow() {
        fun gameFrom(result: String, termination: String) =
            Pgn.parse("[Result \"$result\"]\n[Termination \"$termination\"]\n\n1. e4 e5 $result").games.single().toGame()

        assertEquals(GameStatus.RESIGNATION, gameFrom("1-0", "Bob won by resignation").status)
        assertEquals(GameResult.WHITE_WINS, gameFrom("1-0", "Bob won by resignation").result)
        assertEquals(GameStatus.TIMEOUT, gameFrom("0-1", "Ann won on time").status)
        assertEquals(GameStatus.DRAW_AGREED, gameFrom("1/2-1/2", "Normal").status)
        assertEquals(GameStatus.ONGOING, gameFrom("*", "").status)
    }

    private val chessComStyle = """
        [Event "Live Chess"]
        [Site "Chess.com"]
        [Date "2026.12.01"]
        [White "playerA"]
        [Black "playerB"]
        [Result "1-0"]
        [TimeControl "180"]

        1. e4 {[%clk 0:02:59.9]} 1... e5 {[%clk 0:02:58]} 2. Bc4 {[%clk 0:02:57]} 2... Nc6
        {[%clk 0:02:55]} 3. Qh5 {[%clk 0:02:50]} 3... Nf6 $4 {[%clk 0:02:40]} 4. Qxf7# {[%clk 0:02:45]} 1-0
    """.trimIndent()

    @Test
    fun readsTagsMovesClocksAndResult() {
        val parsed = Pgn.parse(chessComStyle)
        assertTrue(parsed.errors.isEmpty(), parsed.errors.toString())
        val game = parsed.games.single()
        assertEquals("playerA", game.tags["White"])
        assertEquals(listOf("e4", "e5", "Bc4", "Nc6", "Qh5", "Nf6", "Qxf7#"), game.sanMoves)
        assertEquals(GameResult.WHITE_WINS, game.result)
        assertEquals(listOf(179, 178, 177, 175, 170, 160, 165), game.clockSeconds())
        assertEquals(GameStatus.CHECKMATE, game.toGame().status)
    }

    @Test
    fun skipsVariationsNagsAndLineComments() {
        val text = """
            [Event "Test"]
            1. e4 (1. d4 d5 (1... Nf6) 2. c4) e5 ; main line
            2. Nf3 $1 Nc6 *
        """.trimIndent()
        val game = Pgn.parse(text).games.single()
        assertEquals(listOf("e4", "e5", "Nf3", "Nc6"), game.sanMoves)
        assertEquals("main line", game.comments[2])
    }

    @Test
    fun readsMultipleGamesAndReportsBrokenOnes() {
        val text = """
            [Event "One"]
            1. d4 d5 1/2-1/2

            [Event "Broken"]
            1. e4 Ke7 Qxh8 *

            [Event "Three"]
            [SetUp "1"]
            [FEN "4k3/8/8/8/8/8/8/R3K3 b - - 0 1"]
            1... Kd7 2. Ra7+ *
        """.trimIndent()
        val parsed = Pgn.parse(text)
        assertEquals(listOf("One", "Three"), parsed.games.map { it.tags["Event"] })
        assertEquals(1, parsed.errors.single().gameIndex)
        assertEquals(listOf("Kd7", "Ra7+"), parsed.games[1].sanMoves)
    }

    @Test
    fun writeThenReadRoundTrips() {
        val game = listOf("e4", "c5", "Nf3", "d6", "d4", "cxd4", "Nxd4", "Nf6", "Nc3", "a6")
            .fold(Game.new()) { g, san -> g.playSan(san)!! }
        val text = Pgn.write(game, mapOf("White" to "Me", "Black" to "Bot 1200"))
        assertTrue(text.contains("[White \"Me\"]"))
        assertTrue(text.contains("1. e4 c5 2. Nf3 d6"))
        val reread = Pgn.parse(text).games.single()
        assertEquals(game.sanMoves, reread.sanMoves)
    }

    @Test
    fun readsFileWithByteOrderMarkAndWindowsLineEndings() {
        val text = "\uFEFF[Event \"Bom\"]\r\n\r\n1. e4 e5 *\r\n"
        val parsed = Pgn.parse(text)
        assertTrue(parsed.errors.isEmpty(), parsed.errors.toString())
        assertEquals("Bom", parsed.games.single().tags["Event"])
    }
}
