package com.chesstrainer.app.feature.board

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chesstrainer.app.ui.theme.AppColors
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.ui.board.ChessBoard
import com.chesstrainer.ui.board.pieceSymbol

/** Board screen laid out like a mobile chess app: opponent bar, board, player bar, moves, actions. */
@Composable
fun BoardScreen(viewModel: BoardViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        MoveStrip(state.movePairs)
        PlayerBar(name = sideName(state.orientation.opposite), isToMove = state.game.position.sideToMove == state.orientation.opposite)
        ChessBoard(
            position = state.game.position,
            onSquareTap = viewModel::onSquareTap,
            modifier = Modifier.fillMaxWidth(),
            orientation = state.orientation,
            selected = state.selected,
            legalTargets = state.legalTargets,
            lastMove = state.lastMove,
        )
        PlayerBar(name = sideName(state.orientation), isToMove = state.game.position.sideToMove == state.orientation)
        StatusLine(state.statusText, isOver = state.game.isOver)
        Spacer(Modifier.weight(1f))
        ActionBar(
            canUndo = state.canUndo,
            onNewGame = viewModel::newGame,
            onUndo = viewModel::undo,
            onFlip = viewModel::flipBoard,
        )
    }

    state.pendingPromotion?.let {
        PromotionDialog(onChosen = viewModel::onPromotionChosen, onDismiss = viewModel::onPromotionCancelled)
    }
}

private fun sideName(color: Color): String = if (color == Color.WHITE) "White" else "Black"

@Composable
private fun MoveStrip(movePairs: List<String>) {
    val listState = rememberLazyListState()
    LaunchedEffect(movePairs.size) {
        if (movePairs.isNotEmpty()) listState.animateScrollToItem(movePairs.lastIndex)
    }
    LazyRow(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        itemsIndexed(movePairs) { _, text ->
            Text(text, color = AppColors.TextSecondary, fontSize = 14.sp)
        }
    }
}

@Composable
private fun PlayerBar(name: String, isToMove: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .background(AppColors.SurfaceRaised, RoundedCornerShape(6.dp)),
        )
        Text(
            text = name,
            modifier = Modifier.padding(start = 10.dp),
            color = AppColors.TextPrimary,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.weight(1f))
        if (isToMove) {
            Box(
                Modifier
                    .size(10.dp)
                    .background(AppColors.Accent, CircleShape),
            )
        }
    }
}

@Composable
private fun StatusLine(text: String, isOver: Boolean) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        color = if (isOver) AppColors.Accent else AppColors.TextSecondary,
        fontWeight = if (isOver) FontWeight.SemiBold else FontWeight.Normal,
    )
}

@Composable
private fun ActionBar(canUndo: Boolean, onNewGame: () -> Unit, onUndo: () -> Unit, onFlip: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        TextButton(onClick = onNewGame) { Text("New game") }
        TextButton(onClick = onUndo, enabled = canUndo) { Text("Undo") }
        TextButton(onClick = onFlip) { Text("Flip") }
    }
}

@Composable
private fun PromotionDialog(onChosen: (PieceType) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Promote to") },
        text = {
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                PROMOTION_CHOICES.forEach { type ->
                    TextButton(onClick = { onChosen(type) }) {
                        Text(pieceSymbol(type), fontSize = 32.sp)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private val PROMOTION_CHOICES = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
