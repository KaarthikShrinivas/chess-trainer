package com.chesstrainer.app.feature.botgame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.feature.bots.emblem
import com.chesstrainer.app.feature.game.BoardCallbacks
import com.chesstrainer.app.feature.game.CapturedInfo
import com.chesstrainer.app.feature.game.GameAction
import com.chesstrainer.app.feature.game.GameBoardLayout
import com.chesstrainer.app.feature.game.GameScreenModel
import com.chesstrainer.app.feature.game.PlayerInfo
import com.chesstrainer.app.feature.game.PostGameLinks
import com.chesstrainer.app.feature.game.gameOverInfo
import com.chesstrainer.app.feature.game.shownAt
import com.chesstrainer.core.game.label
import com.chesstrainer.core.position.MaterialBalance

/** Play against a bot. */
@Composable
fun BotGameScreen(viewModel: BotGameViewModel, onBack: () -> Unit, links: PostGameLinks = PostGameLinks()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    GameBoardLayout(
        title = "Game with ${state.bot.name}",
        note = state.timeControl?.label,
        model = state.toScreenModel(viewModel, links),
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

private fun BotGameUiState.toScreenModel(viewModel: BotGameViewModel, links: PostGameLinks): GameScreenModel {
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
            subtitle = "${bot.rating}",
            emblem = bot.emblem,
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
        actions = actions(viewModel, links),
        gameOver = gameOverInfo(game, userColor, resultActions(viewModel, links)),
    )
}

/**
 * Undo is offered only in untimed games, as in timed play takebacks would be unfair.
 * A finished game offers its review once it has been saved.
 */
private fun BotGameUiState.actions(viewModel: BotGameViewModel, links: PostGameLinks): List<GameAction> {
    if (engineError != null) return listOf(GameAction("Retry", onClick = viewModel::retryEngine))
    val undo =
        GameAction("Undo", enabled = canUndo, onClick = viewModel::undo).takeUnless {
            isTimed
        }
    if (!game.isOver) {
        return listOfNotNull(
            undo,
            GameAction("Resign", confirmText = "Resign this game?", onClick = viewModel::resign),
        )
    }
    return resultActions(viewModel, links) + listOfNotNull(undo)
}

/** Review and Coach (once the game is saved) and Rematch: on the result card and in the action bar. */
private fun BotGameUiState.resultActions(viewModel: BotGameViewModel, links: PostGameLinks): List<GameAction> {
    val savedId = savedGameId
    return listOf(
        GameAction("Review", enabled = savedId != null) { savedId?.let(links.onOpenReview) },
        GameAction("Coach", enabled = savedId != null) { savedId?.let(links.onOpenTutor) },
        GameAction("Rematch", onClick = viewModel::rematch),
    )
}
