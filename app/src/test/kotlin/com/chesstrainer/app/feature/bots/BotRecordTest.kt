package com.chesstrainer.app.feature.bots

import com.chesstrainer.bots.BotCatalog
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.model.Color
import com.chesstrainer.gamestore.GameInfo
import com.chesstrainer.gamestore.StoredGame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BotRecordTest {

    private val dax = requireNotNull(botNamed("Dax"))

    private fun game(
        opponent: String,
        result: GameResult,
        userColor: Color? = Color.WHITE,
        timeControl: String? = null,
        sourceId: String? = null,
    ): StoredGame {
        val (white, black) = if (userColor == Color.BLACK) opponent to "You" else "You" to opponent
        val info = GameInfo(white, black, userColor, timeControl = timeControl, sourceId = sourceId)
        return StoredGame("id", 0, info, result, termination = "", pgn = "", hasReview = false)
    }

    @Test
    fun countsOnlyGamesAgainstTheLastBot() {
        val record = BotRecord.latest(
            listOf(
                game("hikaru", GameResult.WHITE_WINS, sourceId = "chess.com/1"),
                game("Dax", GameResult.WHITE_WINS, timeControl = "600+0"),
                game("Mira", GameResult.BLACK_WINS),
                game("Dax", GameResult.WHITE_WINS, userColor = Color.BLACK),
                game("Dax", GameResult.WHITE_WINS),
                game("Dax", GameResult.DRAW),
            ),
        )!!
        assertEquals(dax, record.bot)
        assertEquals(Color.WHITE, record.userColor)
        assertEquals("600+0", record.timeControl?.id)
        assertEquals("You lead 2 to 1", record.scoreText)
    }

    @Test
    fun noRecordWithoutABotGame() {
        val imported = game("Dax", GameResult.WHITE_WINS, sourceId = "chess.com/1")
        val analysis = game("Dax", GameResult.WHITE_WINS, userColor = null)
        assertNull(BotRecord.latest(listOf(imported, analysis)))
    }

    @Test
    fun everyBotHasItsOwnPiece() {
        assertEquals(BotCatalog.all.size, BotCatalog.all.map { it.emblem }.toSet().size)
    }
}
