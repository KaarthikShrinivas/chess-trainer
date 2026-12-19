package com.chesstrainer.app.feature.board

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chesstrainer.app.feature.game.BoardCallbacks
import com.chesstrainer.app.feature.game.CapturedInfo
import com.chesstrainer.app.feature.game.GameAction
import com.chesstrainer.app.feature.game.GameBoardLayout
import com.chesstrainer.app.feature.game.GameScreenModel
import com.chesstrainer.app.feature.game.PlayerInfo
import com.chesstrainer.app.feature.game.shownAt
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.position.MaterialBalance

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
    // While browsing, moves are played from the shown position, so its side is the one to move.
    val shown = game.shownAt(history)
    val shownIsOver = shownGame.isOver
    val material = MaterialBalance.of(shown.position)
    fun player(color: Color) = PlayerInfo(
        name = if (color == Color.WHITE) "White" else "Black",
        isToMove = !shownIsOver && shown.position.sideToMove == color,
        captured = CapturedInfo.of(material, color),
    )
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
            GameAction("New game", Icons.Filled.Add, onClick = viewModel::newGame),
            GameAction("Undo", Icons.AutoMirrored.Filled.Undo, enabled = canUndo, onClick = viewModel::undo),
            GameAction("Flip", Icons.Filled.SwapVert, onClick = viewModel::flipBoard),
        ),
    )
}
