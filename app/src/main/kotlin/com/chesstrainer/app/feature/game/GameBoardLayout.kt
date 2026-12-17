package com.chesstrainer.app.feature.game

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.chesstrainer.app.ui.components.InitialAvatar
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.theme.AppColors
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.ui.board.ChessBoard
import com.chesstrainer.ui.board.PieceImage

/** Height kept free around the board in portrait: two player bars, status, actions and a few move rows. */
private val PORTRAIT_CHROME = 300.dp
private val MIN_BOARD = 160.dp
private const val LANDSCAPE_BOARD_SHARE = 0.6f
private val PROMOTION_CHOICES = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

/** User input callbacks for a playable board and its move history. */
class BoardCallbacks(
    val onSquareTap: (Square) -> Unit,
    val onPromotionChosen: (PieceType) -> Unit,
    val onPromotionCancelled: () -> Unit,
    val onHistoryStep: (HistoryStep) -> Unit,
    val onGoToPly: (Int) -> Unit,
)

/**
 * Shared game screen: top bar, player bars, board, moves, status and actions.
 * Portrait stacks everything; landscape puts the board left at full height and the panel right,
 * so the board never overflows the screen.
 */
@Composable
fun GameBoardLayout(title: String, model: GameScreenModel, callbacks: BoardCallbacks, onBack: () -> Unit) {
    GameSoundEffect(model)
    Column(Modifier.fullScreen()) {
        ScreenTopBar(title, onBack = onBack)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth > maxHeight) {
                LandscapeLayout(model, callbacks, min(maxHeight, maxWidth * LANDSCAPE_BOARD_SHARE))
            } else {
                PortraitLayout(model, callbacks, min(maxWidth, (maxHeight - PORTRAIT_CHROME).coerceAtLeast(MIN_BOARD)))
            }
        }
    }
    if (model.input.pendingPromotion != null) {
        PromotionDialog(
            piece = { type -> Piece(model.position.sideToMove, type) },
            onChosen = callbacks.onPromotionChosen,
            onDismiss = callbacks.onPromotionCancelled,
        )
    }
}

@Composable
private fun PortraitLayout(model: GameScreenModel, callbacks: BoardCallbacks, boardSize: Dp) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        PlayerBar(model.topPlayer)
        Board(model, callbacks.onSquareTap, boardSize)
        PlayerBar(model.bottomPlayer)
        StatusLine(model)
        MoveTable(model.moves, model.shownPly, callbacks.onGoToPly, Modifier.weight(1f))
        ActionBar(model, callbacks.onHistoryStep)
    }
}

@Composable
private fun LandscapeLayout(model: GameScreenModel, callbacks: BoardCallbacks, boardSize: Dp) {
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
            Board(model, callbacks.onSquareTap, boardSize)
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            PlayerBar(model.topPlayer)
            StatusLine(model)
            MoveTable(model.moves, model.shownPly, callbacks.onGoToPly, Modifier.weight(1f))
            PlayerBar(model.bottomPlayer)
            ActionBar(model, callbacks.onHistoryStep)
        }
    }
}

@Composable
private fun Board(model: GameScreenModel, onSquareTap: (Square) -> Unit, size: Dp) {
    ChessBoard(
        position = model.position,
        onSquareTap = onSquareTap,
        modifier = Modifier.size(size),
        orientation = model.orientation,
        selected = model.input.selected,
        legalTargets = model.input.legalTargets,
        lastMove = model.lastMove,
    )
}

@Composable
private fun PlayerBar(player: PlayerInfo) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InitialAvatar(player.name, size = 36.dp)
        Column(Modifier.padding(start = 10.dp).weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(player.name, color = AppColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                player.subtitle?.let {
                    Text(it, color = AppColors.TextSecondary, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                }
            }
            CapturedPiecesRow(player.captured, Modifier.padding(top = 2.dp))
        }
        when {
            player.isThinking -> CircularProgressIndicator(Modifier.size(18.dp), color = AppColors.Accent, strokeWidth = 2.dp)
            player.isToMove && player.clock == null -> Box(Modifier.size(10.dp).background(AppColors.Accent, CircleShape))
        }
        player.clock?.let { ClockBox(it, Modifier.padding(start = 10.dp)) }
    }
}

/** Clock on the right of a player bar: bright while running, red when low. */
@Composable
private fun ClockBox(clock: ClockDisplay, modifier: Modifier = Modifier) {
    val background = when {
        clock.isRunning && clock.isLow -> AppColors.Danger
        clock.isRunning -> AppColors.TextPrimary
        else -> AppColors.SurfaceRaised
    }
    val textColor = if (clock.isRunning && !clock.isLow) AppColors.Background else AppColors.TextPrimary
    Text(
        text = clock.text,
        modifier = modifier
            .background(background, RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        color = textColor,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace,
    )
}

/** Game status, or which move is on screen while browsing history. */
@Composable
private fun StatusLine(model: GameScreenModel) {
    val isOver = model.isOver && model.isLive
    Text(
        text = if (model.isLive) model.statusText else model.historyStatus(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        color = if (isOver) AppColors.Accent else AppColors.TextSecondary,
        fontWeight = if (isOver) FontWeight.SemiBold else FontWeight.Normal,
    )
}

/** Screen actions on the left, history arrows on the right. */
@Composable
private fun ActionBar(model: GameScreenModel, onHistoryStep: (HistoryStep) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.Surface)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        model.actions.forEach { action ->
            TextButton(onClick = action.onClick, enabled = action.enabled) { Text(action.label) }
        }
        HistoryButton(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            description = "Previous move. Hold for the start",
            enabled = model.shownPly > 0,
            onClick = { onHistoryStep(HistoryStep.BACK) },
            onLongClick = { onHistoryStep(HistoryStep.FIRST) },
        )
        HistoryButton(
            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            description = "Next move. Hold for the latest",
            enabled = !model.isLive,
            onClick = { onHistoryStep(HistoryStep.FORWARD) },
            onLongClick = { onHistoryStep(HistoryStep.LAST) },
        )
    }
}

/** Arrow button: tap steps one move, a long press jumps to the start or the end. */
@Composable
private fun HistoryButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .combinedClickable(enabled = enabled, onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(32.dp),
            tint = if (enabled) AppColors.TextPrimary else AppColors.TextSecondary.copy(alpha = 0.4f),
        )
    }
}

@Composable
private fun PromotionDialog(piece: (PieceType) -> Piece, onChosen: (PieceType) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Promote to") },
        text = {
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                PROMOTION_CHOICES.forEach { type ->
                    TextButton(onClick = { onChosen(type) }) {
                        PieceImage(piece(type), contentDescription = type.name.lowercase(), modifier = Modifier.size(44.dp))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
