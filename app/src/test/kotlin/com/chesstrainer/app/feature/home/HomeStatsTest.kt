package com.chesstrainer.app.feature.home

import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.model.Color
import com.chesstrainer.gamestore.GameInfo
import com.chesstrainer.gamestore.StoredGame
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeStatsTest {
    private fun game(result: GameResult, reviewed: Boolean = false, side: Color? = Color.WHITE) = StoredGame(
        id = result.name + reviewed,
        playedAtMillis = 0,
        info = GameInfo("A", "B", side),
        result = result,
        termination = "",
        pgn = "",
        hasReview = reviewed,
    )

    @Test
    fun countsWinsOnlyAmongDecidedGames() {
        val stats = HomeStats.of(
            listOf(game(GameResult.WHITE_WINS, reviewed = true), game(GameResult.BLACK_WINS), game(GameResult.UNKNOWN)),
        )
        assertEquals(HomeStats(games = 3, winRatePercent = 50, reviewed = 1), stats)
    }

    @Test
    fun noWinRateWithoutResults() {
        assertEquals(null, HomeStats.of(emptyList()).winRatePercent)
    }

    @Test
    fun greetsByTimeOfDay() {
        assertEquals("Good morning", greetingFor(LocalTime.of(8, 0)))
        assertEquals("Good afternoon", greetingFor(LocalTime.of(13, 0)))
        assertEquals("Good evening", greetingFor(LocalTime.of(22, 0)))
        assertEquals("Good evening", greetingFor(LocalTime.of(2, 0)))
    }
}
