package com.chesstrainer.app.feature.board

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.theme.AppColors
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.ui.board.ChessBoard
import com.chesstrainer.ui.board.PieceImage

/** Height kept free around the board in portrait: top bar, two player bars, moves, status, actions. */
private val PORTRAIT_CHROME = 260.dp
private const val LANDSCAPE_BOARD_SHARE = 0.6f

/**
 * Board screen. Portrait stacks everything around the board; landscape puts the board on the
 * left at full height and the game panel on the right, so the board never overflows the screen.
 */
@Composable
fun BoardScreen(onBack: () -> Unit, viewModel: BoardViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = BoardActions(
        onSquareTap = viewModel::onSquareTap,
        onNewGame = viewModel::newGame,
        onUndo = viewModel::undo,
        onFlip = viewModel::flipBoard,
    )

    Column(Modifier.fullScreen()) {
        ScreenTopBar("Analysis board", onBack = onBack)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val isLandscape = maxWidth > maxHeight
            if (isLandscape) {
                val boardSize = min(maxHeight, maxWidth * LANDSCAPE_BOARD_SHARE)
                LandscapeLayout(state, actions, boardSize)
            } else {
                val boardSize = min(maxWidth, (maxHeight - PORTRAIT_CHROME).coerceAtLeast(MIN_BOARD))
                PortraitLayout(state, actions, boardSize)
            }
        }
    }

    state.pendingPromotion?.let {
        PromotionDialog(
            color = state.game.position.sideToMove,
            onChosen = viewModel::onPromotionChosen,
            onDismiss = viewModel::onPromotionCancelled,
        )
    }
}

private val MIN_BOARD = 160.dp

/** Callbacks the layouts need, grouped to keep signatures short. */
private class BoardActions(
    val onSquareTap: (Square) -> Unit,
    val onNewGame: () -> Unit,
    val onUndo: () -> Unit,
    val onFlip: () -> Unit,
)

@Composable
private fun PortraitLayout(state: BoardUiState, actions: BoardActions, boardSize: Dp) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        MoveStrip(state.movePairs)
        PlayerBar(sideName(state.orientation.opposite), state.isToMove(state.orientation.opposite))
        Board(state, actions, boardSize)
        PlayerBar(sideName(state.orientation), state.isToMove(state.orientation))
        StatusLine(state.statusText, isOver = state.game.isOver)
        Spacer(Modifier.weight(1f))
        ActionBar(state.canUndo, actions)
    }
}

@Composable
private fun LandscapeLayout(state: BoardUiState, actions: BoardActions, boardSize: Dp) {
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
            Board(state, actions, boardSize)
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            PlayerBar(sideName(state.orientation.opposite), state.isToMove(state.orientation.opposite))
            StatusLine(state.statusText, isOver = state.game.isOver)
            MoveGrid(state.movePairs, Modifier.weight(1f))
            PlayerBar(sideName(state.orientation), state.isToMove(state.orientation))
            ActionBar(state.canUndo, actions)
        }
    }
}

@Composable
private fun Board(state: BoardUiState, actions: BoardActions, size: Dp) {
    ChessBoard(
        position = state.game.position,
        onSquareTap = actions.onSquareTap,
        modifier = Modifier.size(size),
        orientation = state.orientation,
        selected = state.selected,
        legalTargets = state.legalTargets,
        lastMove = state.lastMove,
    )
}

private fun BoardUiState.isToMove(color: Color): Boolean = !game.isOver && game.position.sideToMove == color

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
            .background(AppColors.Surface)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(movePairs) { text -> Text(text, color = AppColors.TextSecondary, fontSize = 14.sp) }
    }
}

/** Wrapping move list for the landscape side panel. */
@Composable
private fun MoveGrid(movePairs: List<String>, modifier: Modifier) {
    val scroll = rememberScrollState()
    LaunchedEffect(movePairs.size) { scroll.animateScrollTo(scroll.maxValue) }
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .background(AppColors.Surface, RoundedCornerShape(8.dp))
            .verticalScroll(scroll)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        movePairs.forEach { Text(it, color = AppColors.TextSecondary, fontSize = 14.sp) }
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
            Box(Modifier.size(10.dp).background(AppColors.Accent, CircleShape))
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
private fun ActionBar(canUndo: Boolean, actions: BoardActions) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.Surface)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        TextButton(onClick = actions.onNewGame) { Text("New game") }
        TextButton(onClick = actions.onUndo, enabled = canUndo) { Text("Undo") }
        TextButton(onClick = actions.onFlip) { Text("Flip") }
    }
}

@Composable
private fun PromotionDialog(color: Color, onChosen: (PieceType) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Promote to") },
        text = {
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                PROMOTION_CHOICES.forEach { type ->
                    TextButton(onClick = { onChosen(type) }) {
                        PieceImage(Piece(color, type), contentDescription = type.name.lowercase(), modifier = Modifier.size(44.dp))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private val PROMOTION_CHOICES = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
