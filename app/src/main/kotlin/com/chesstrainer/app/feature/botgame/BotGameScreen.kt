package com.chesstrainer.app.feature.botgame

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.School
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.feature.game.BoardCallbacks
import com.chesstrainer.app.feature.game.CapturedInfo
import com.chesstrainer.app.feature.game.GameAction
import com.chesstrainer.app.feature.game.GameBoardLayout
import com.chesstrainer.app.feature.game.GameScreenModel
import com.chesstrainer.app.feature.game.PlayerInfo
import com.chesstrainer.app.feature.game.PostGameLinks
import com.chesstrainer.app.feature.game.gameOverInfo
import com.chesstrainer.app.feature.game.shownAt
import com.chesstrainer.core.position.MaterialBalance

/** Play against a bot. */
@Composable
fun BotGameScreen(viewModel: BotGameViewModel, onBack: () -> Unit, links: PostGameLinks = PostGameLinks()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    GameBoardLayout(
        title = state.title(),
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
        actions = actions(viewModel, links),
        gameOver = gameOverInfo(game, userColor, resultActions(viewModel, links)),
    )
}

/** "vs Mira · 3 | 2" for timed games, "vs Mira" otherwise. */
private fun BotGameUiState.title(): String = listOfNotNull("vs ${bot.name}", timeControl?.label).joinToString(" · ")

/**
 * Undo is offered only in untimed games, as in timed play takebacks would be unfair.
 * A finished game offers its review once it has been saved.
 */
private fun BotGameUiState.actions(viewModel: BotGameViewModel, links: PostGameLinks): List<GameAction> {
    if (engineError != null) return listOf(GameAction("Retry", Icons.Filled.Refresh, onClick = viewModel::retryEngine))
    val undo =
        GameAction("Undo", Icons.AutoMirrored.Filled.Undo, enabled = canUndo, onClick = viewModel::undo).takeUnless {
            isTimed
        }
    if (!game.isOver) {
        return listOfNotNull(
            undo,
            GameAction("Resign", Icons.Filled.Flag, confirmText = "Resign this game?", onClick = viewModel::resign),
        )
    }
    return resultActions(viewModel, links) + listOfNotNull(undo)
}

/** Review and Tutor (once the game is saved) and Rematch: on the result card and in the action bar. */
private fun BotGameUiState.resultActions(viewModel: BotGameViewModel, links: PostGameLinks): List<GameAction> {
    val savedId = savedGameId
    return listOf(
        GameAction("Review", Icons.Filled.Insights, enabled = savedId != null) { savedId?.let(links.onOpenReview) },
        GameAction("Tutor", Icons.Filled.School, enabled = savedId != null) { savedId?.let(links.onOpenTutor) },
        GameAction("Rematch", Icons.Filled.Replay, onClick = viewModel::rematch),
    )
}
