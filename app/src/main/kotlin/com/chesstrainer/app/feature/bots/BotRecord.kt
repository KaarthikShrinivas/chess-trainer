package com.chesstrainer.app.feature.bots

import com.chesstrainer.bots.BotProfile
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.model.Color
import com.chesstrainer.gamestore.StoredGame

/** The bot the user played last, how that game was set up, and the score between them so far. */
data class BotRecord(
    val bot: BotProfile,
    val userColor: Color,
    val timeControl: TimeControl?,
    val wins: Int,
    val losses: Int,
) {
    /** "You lead 3 to 2", "Dax leads 2 to 1" or "Level at 1 each"; null before anyone has won. */
    val scoreText: String?
        get() = when {
            wins == 0 && losses == 0 -> null
            wins > losses -> "You lead $wins to $losses"
            losses > wins -> "${bot.name} leads $losses to $wins"
            else -> "Level at $wins each"
        }

    companion object {
        /** The record against the most recent bot in [games] (newest first); null when no bot was played. */
        fun latest(games: List<StoredGame>): BotRecord? {
            val botGames = games.mapNotNull(::botGame)
            val last = botGames.firstOrNull() ?: return null
            val series = botGames.filter { it.bot == last.bot }
            return BotRecord(
                bot = last.bot,
                userColor = last.userColor,
                timeControl = last.game.info.timeControl?.let(TimeControl::parse),
                wins = series.count { it.game.result == GameResult.winFor(it.userColor) },
                losses = series.count { it.game.result == GameResult.winFor(it.userColor.opposite) },
            )
        }

        private class BotGame(val game: StoredGame, val bot: BotProfile, val userColor: Color)

        /** [game] as a bot game; null for imported games and games where the user moved both sides. */
        private fun botGame(game: StoredGame): BotGame? {
            val userColor = game.info.userColor ?: return null
            if (game.info.sourceId != null) return null
            val opponent = if (userColor == Color.WHITE) game.info.black else game.info.white
            return botNamed(opponent)?.let { BotGame(game, it, userColor) }
        }
    }
}
