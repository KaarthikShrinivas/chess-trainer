package com.chesstrainer.app.feature.botgame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.feature.game.BoardCallbacks
import com.chesstrainer.app.feature.game.CapturedInfo
import com.chesstrainer.app.feature.game.GameAction
import com.chesstrainer.app.feature.game.GameBoardLayout
import com.chesstrainer.app.feature.game.GameScreenModel
import com.chesstrainer.app.feature.game.PlayerInfo
import com.chesstrainer.app.feature.game.shownAt
import com.chesstrainer.core.position.MaterialBalance

/** Play against a bot. */
@Composable
fun BotGameScreen(viewModel: BotGameViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    GameBoardLayout(
        title = state.title(),
        model = state.toScreenModel(viewModel),
        callbacks = BoardCallbacks(
            onSquareTap = viewModel::onSquareTap,
            onPromotionChosen = viewModel::onPromotionChosen,
            onPromotionCancelled = viewModel::onPromotionCancelled,
            onHistoryStep = viewModel::onHistoryStep,
            onGoToPly = viewModel::onGoToPly,
        ),
        onBack = onBack,
    )
}

private fun BotGameUiState.toScreenModel(viewModel: BotGameViewModel): GameScreenModel {
    val shown = game.shownAt(history)
    val material = MaterialBalance.of(shown.position)
    return GameScreenModel(
        position = shown.position,
        orientation = userColor,
        input = input,
        lastMove = shown.lastMove,
        moves = game.sanMoves,
        shownPly = shown.ply,
        statusText = statusText,
        isOver = game.isOver,
        topPlayer = PlayerInfo(
            name = bot.name,
            subtitle = "(${bot.rating}) · ${bot.style.label}",
            isToMove = !game.isOver && game.position.sideToMove == botColor,
            isThinking = isBotThinking,
            clock = clockFor(botColor),
            captured = CapturedInfo.of(material, botColor),
        ),
        bottomPlayer = PlayerInfo(
            name = "You",
            isToMove = isUsersTurn,
            clock = clockFor(userColor),
            captured = CapturedInfo.of(material, userColor),
        ),
        actions = actions(viewModel),
    )
}

/** "vs Mira · 3 | 2" for timed games, "vs Mira" otherwise. */
private fun BotGameUiState.title(): String =
    listOfNotNull("vs ${bot.name}", timeControl?.label).joinToString(" · ")

/** Undo is offered only in untimed games, as in timed play takebacks would be unfair. */
private fun BotGameUiState.actions(viewModel: BotGameViewModel): List<GameAction> {
    if (engineError != null) return listOf(GameAction("Retry", onClick = viewModel::retryEngine))
    val undo = GameAction("Undo", enabled = canUndo, onClick = viewModel::undo).takeUnless { isTimed }
    val finish = if (game.isOver) GameAction("Rematch", onClick = viewModel::rematch) else GameAction("Resign", onClick = viewModel::resign)
    return listOfNotNull(undo, finish)
}
