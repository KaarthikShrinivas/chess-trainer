package com.chesstrainer.app.feature.home

import com.chesstrainer.app.feature.games.Outcome
import com.chesstrainer.app.feature.games.outcome
import com.chesstrainer.gamestore.StoredGame
import java.time.LocalTime
import kotlin.math.roundToInt

/** Numbers in the Home stats strip. [winRatePercent] is null until a game has a result for the user. */
data class HomeStats(val games: Int, val winRatePercent: Int?, val reviewed: Int) {
    companion object {
        fun of(games: List<StoredGame>): HomeStats {
            val decided = games.map { it.outcome() }.filter { it != Outcome.UNFINISHED }
            val wins = decided.count { it == Outcome.WON }
            val winRate = if (decided.isEmpty()) null else (wins * 100.0 / decided.size).roundToInt()
            return HomeStats(games.size, winRate, games.count { it.hasReview })
        }
    }
}

/** "Good morning" before noon, "Good afternoon" until 6 pm, then "Good evening". */
fun greetingFor(time: LocalTime): String = when (time.hour) {
    in MORNING_START until NOON -> "Good morning"
    in NOON until EVENING_START -> "Good afternoon"
    else -> "Good evening"
}

private const val MORNING_START = 4
private const val NOON = 12
private const val EVENING_START = 18
