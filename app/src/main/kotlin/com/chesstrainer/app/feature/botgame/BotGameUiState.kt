package com.chesstrainer.app.feature.botgame

import com.chesstrainer.app.feature.game.MoveInputState
import com.chesstrainer.app.feature.game.describeStatus
import com.chesstrainer.bots.BotProfile
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.model.Color

/** State of a game against a bot. */
data class BotGameUiState(
    val bot: BotProfile,
    val userColor: Color,
    val game: Game = Game.new(),
    val input: MoveInputState = MoveInputState.Idle,
    val isBotThinking: Boolean = false,
    val engineError: String? = null,
) {
    val botColor: Color
        get() = userColor.opposite

    val isUsersTurn: Boolean
        get() = !game.isOver && game.position.sideToMove == userColor

    /** True when at least one of the user's own moves can be taken back. */
    val canUndo: Boolean
        get() = !isBotThinking && game.ply >= if (userColor == Color.WHITE) 1 else 2

    val statusText: String
        get() = when {
            engineError != null -> "Engine problem: $engineError"
            game.isOver -> "${describeStatus(game)}. ${outcomeForUser()}"
            isBotThinking -> "${bot.name} is thinking..."
            game.position.isInCheck() -> "Your move. You are in check"
            else -> "Your move"
        }

    private fun outcomeForUser(): String = when (game.result) {
        GameResult.DRAW -> "Draw"
        GameResult.winFor(userColor) -> "You won!"
        GameResult.UNKNOWN -> ""
        else -> "${bot.name} won"
    }
}
