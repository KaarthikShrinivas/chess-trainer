package com.chesstrainer.importer

import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.game.GameStatus
import com.chesstrainer.core.model.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PgnImporterTest {

    private val twoGamesAndAVariant = """
        [White "Kaarthik"]
        [Black "Friend"]
        [Result "1-0"]
        [UTCDate "2026.12.01"]
        [UTCTime "10:30:00"]
        [TimeControl "600"]
        [Termination "Kaarthik won by resignation"]

        1. e4 e5 2. Nf3 Nc6 1-0

        [White "Friend"]
        [Black "kaarthik"]
        [Result "1-0"]
        [Date "2026.11.30"]
        [Termination "Friend won on time"]

        1. d4 d5 1-0

        [White "A"]
        [Black "B"]
        [Variant "Chess960"]
        [Result "*"]

        *
    """.trimIndent()

    @Test
    fun readsStandardGamesWithSideDateAndResult() {
        val batch = PgnImporter.read(twoGamesAndAVariant, userName = "KAARTHIK")
        assertEquals(2, batch.games.size)
        assertEquals(1, batch.notStandard)

        val first = batch.games[0]
        assertEquals(Color.WHITE, first.info.userColor)
        assertEquals("600+0", first.info.timeControl)
        assertEquals(GameResult.WHITE_WINS, first.game.result)
        assertEquals(GameStatus.RESIGNATION, first.game.status)
        assertEquals("Kaarthik won by resignation", first.termination)
        assertEquals(1_796_121_000_000L, first.playedAtMillis) // 2026-12-01 10:30 UTC

        val second = batch.games[1]
        assertEquals(Color.BLACK, second.info.userColor)
        assertEquals(GameStatus.TIMEOUT, second.game.status)
        assertNull(second.info.timeControl)
    }

    @Test
    fun unknownUserLeavesSideOpen() {
        val batch = PgnImporter.read(twoGamesAndAVariant, userName = null)
        assertNull(batch.games[0].info.userColor)
    }

    @Test
    fun normalisesTimeControls() {
        assertEquals("180+2", TimeControls.normalise("180+2"))
        assertEquals("60+0", TimeControls.normalise("60"))
        assertEquals(TimeControls.DAILY, TimeControls.normalise("1/86400"))
        assertNull(TimeControls.normalise("-"))
    }

    @Test
    fun unknownDatesGiveNull() {
        assertNull(PgnDates.playedAt(mapOf("Date" to "2026.??.??")))
        assertNull(PgnDates.playedAt(emptyMap()))
    }
}
