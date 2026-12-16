package com.chesstrainer.app.feature.botgame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.feature.game.BoardCallbacks
import com.chesstrainer.app.feature.game.GameAction
import com.chesstrainer.app.feature.game.GameBoardLayout
import com.chesstrainer.app.feature.game.GameScreenModel
import com.chesstrainer.app.feature.game.PlayerInfo
import com.chesstrainer.app.feature.game.movePairs

/** Play against a bot. */
@Composable
fun BotGameScreen(viewModel: BotGameViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    GameBoardLayout(
        title = "vs ${state.bot.name}",
        model = state.toScreenModel(viewModel),
        callbacks = BoardCallbacks(viewModel::onSquareTap, viewModel::onPromotionChosen, viewModel::onPromotionCancelled),
        onBack = onBack,
    )
}

private fun BotGameUiState.toScreenModel(viewModel: BotGameViewModel): GameScreenModel = GameScreenModel(
    position = game.position,
    orientation = userColor,
    input = input,
    lastMove = game.moves.lastOrNull(),
    movePairs = game.movePairs(),
    statusText = statusText,
    isOver = game.isOver,
    topPlayer = PlayerInfo(
        name = bot.name,
        subtitle = "About ${bot.rating} · ${bot.style.label}",
        isToMove = !game.isOver && game.position.sideToMove == botColor,
        isThinking = isBotThinking,
    ),
    bottomPlayer = PlayerInfo(name = "You", isToMove = isUsersTurn),
    actions = actions(viewModel),
)

private fun BotGameUiState.actions(viewModel: BotGameViewModel): List<GameAction> = when {
    engineError != null -> listOf(GameAction("Retry", onClick = viewModel::retryEngine))
    game.isOver -> listOf(
        GameAction("Undo", enabled = canUndo, onClick = viewModel::undo),
        GameAction("Rematch", onClick = viewModel::rematch),
    )
    else -> listOf(
        GameAction("Undo", enabled = canUndo, onClick = viewModel::undo),
        GameAction("Resign", onClick = viewModel::resign),
    )
}
