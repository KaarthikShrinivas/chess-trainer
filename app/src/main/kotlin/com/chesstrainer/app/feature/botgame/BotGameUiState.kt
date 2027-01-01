package com.chesstrainer.app.feature.botgame

import com.chesstrainer.app.feature.game.ClockDisplay
import com.chesstrainer.app.feature.game.HistoryView
import com.chesstrainer.app.feature.game.MoveInputState
import com.chesstrainer.app.feature.game.clockDisplay
import com.chesstrainer.app.feature.game.isLive
import com.chesstrainer.app.feature.game.reasonText
import com.chesstrainer.bots.BotProfile
import com.chesstrainer.core.clock.ChessClock
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.model.Color

/**
 * State of a game against a bot.
 *
 * @property timeControl null for an untimed game.
 * @property now time of the last clock reading, used to show remaining time.
 * @property history which move is on screen; the game itself always continues from the latest one.
 */
data class BotGameUiState(
    val bot: BotProfile,
    val userColor: Color,
    val timeControl: TimeControl? = null,
    val game: Game = Game.new(),
    val input: MoveInputState = MoveInputState.Idle,
    val isBotThinking: Boolean = false,
    val engineError: String? = null,
    val clock: ChessClock? = timeControl?.let(ChessClock::start),
    val now: Long = 0,
    val history: HistoryView = HistoryView.LIVE,
    /** Id of this game in the saved games, once it has ended and been saved. */
    val savedGameId: String? = null,
) {
    val botColor: Color
        get() = userColor.opposite

    val isTimed: Boolean
        get() = clock != null

    val isViewingHistory: Boolean
        get() = !history.isLive(game.ply)

    val isUsersTurn: Boolean
        get() = !game.isOver && game.position.sideToMove == userColor

    /** Takebacks are only allowed in untimed games, and only once the user has moved. */
    val canUndo: Boolean
        get() = !isTimed && !isBotThinking && game.ply >= if (userColor == Color.WHITE) 1 else 2

    /** Clock shown in a player bar, or null in untimed games. */
    fun clockFor(color: Color): ClockDisplay? =
        clock?.let { clockDisplay(it.remaining(color, now), isRunning = it.running == color) }

    val statusText: String
        get() = when {
            engineError != null -> "Engine problem: $engineError"
            game.isOver -> "${outcomeForUser()} ${reasonText(game.status)}".trim()
            isBotThinking -> "${bot.name} is thinking..."
            game.position.isInCheck() -> "Your move. You are in check"
            else -> "Your move"
        }

    /** "You won", "Dax won" or "Draw", followed in the status line by how ("by checkmate"). */
    private fun outcomeForUser(): String = when (game.result) {
        GameResult.DRAW -> "Draw"
        GameResult.winFor(userColor) -> "You won"
        GameResult.UNKNOWN -> "Game over"
        else -> "${bot.name} won"
    }
}
