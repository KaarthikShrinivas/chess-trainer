package com.chesstrainer.app.feature.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chesstrainer.app.feature.game.BoardCallbacks
import com.chesstrainer.app.feature.game.GameAction
import com.chesstrainer.app.feature.game.GameBoardLayout
import com.chesstrainer.app.feature.game.GameScreenModel
import com.chesstrainer.app.feature.game.PlayerInfo
import com.chesstrainer.app.feature.game.shownAt
import com.chesstrainer.core.model.Color

/** Analysis board screen: both sides are moved by hand. */
@Composable
fun BoardScreen(onBack: () -> Unit, viewModel: BoardViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    GameBoardLayout(
        title = "Analysis board",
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

private fun BoardUiState.toScreenModel(viewModel: BoardViewModel): GameScreenModel {
    fun player(color: Color) = PlayerInfo(
        name = if (color == Color.WHITE) "White" else "Black",
        isToMove = !game.isOver && game.position.sideToMove == color,
    )
    val shown = game.shownAt(history)
    return GameScreenModel(
        position = shown.position,
        orientation = orientation,
        input = input,
        lastMove = shown.lastMove,
        moves = game.sanMoves,
        shownPly = shown.ply,
        statusText = statusText,
        isOver = game.isOver,
        topPlayer = player(orientation.opposite),
        bottomPlayer = player(orientation),
        actions = listOf(
            GameAction("New game", onClick = viewModel::newGame),
            GameAction("Undo", enabled = canUndo, onClick = viewModel::undo),
            GameAction("Flip", onClick = viewModel::flipBoard),
        ),
    )
}
