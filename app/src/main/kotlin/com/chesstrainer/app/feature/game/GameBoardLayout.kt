package com.chesstrainer.app.feature.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.chesstrainer.app.ui.components.InitialAvatar
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.settings.LocalBoardTheme
import com.chesstrainer.app.ui.components.boardFrame
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.app.ui.theme.TABULAR_NUMBERS
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.ui.board.ChessBoard
import com.chesstrainer.ui.board.PieceImage

/** Height kept free around the board in portrait: move strip, two player bars, status and actions. */
private val PORTRAIT_CHROME = 260.dp
private val MIN_BOARD = 160.dp
private const val LANDSCAPE_BOARD_SHARE = 0.6f
private const val DISABLED_ALPHA = 0.38f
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

/** Board-first portrait: one-line move strip on top, the board as large as fits, actions at the bottom. */
@Composable
private fun PortraitLayout(model: GameScreenModel, callbacks: BoardCallbacks, boardSize: Dp) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        MoveStrip(
            moves = model.moves,
            shownPly = model.shownPly,
            onGoToPly = callbacks.onGoToPly,
            modifier = Modifier.padding(horizontal = Spacing.s, vertical = Spacing.xs),
        )
        // Equal flexible space above and below keeps players and board centred on tall screens.
        Spacer(Modifier.weight(1f))
        PlayerBar(model.topPlayer)
        Board(model, callbacks.onSquareTap, boardSize)
        PlayerBar(model.bottomPlayer)
        StatusLine(model)
        Spacer(Modifier.weight(1f))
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

/** The board, with the result card popping in over it when the game ends. */
@Composable
private fun Board(model: GameScreenModel, onSquareTap: (Square) -> Unit, size: Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        PlainBoard(model, onSquareTap, size)
        GameOverCard(model.gameOver.takeIf { model.isLive })
    }
}

@Composable
private fun PlainBoard(model: GameScreenModel, onSquareTap: (Square) -> Unit, size: Dp) {
    ChessBoard(
        position = model.position,
        onSquareTap = onSquareTap,
        modifier = Modifier.size(size).boardFrame(),
        theme = LocalBoardTheme.current,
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
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InitialAvatar(player.name, size = 36.dp)
        Column(Modifier.padding(start = Spacing.m).weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(player.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                player.subtitle?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
            CapturedPiecesRow(player.captured, Modifier.padding(top = 2.dp))
        }
        when {
            player.isThinking -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            player.isToMove && player.clock == null -> Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
        }
        player.clock?.let { ClockBox(it, Modifier.padding(start = Spacing.m)) }
    }
}

/** Clock on the right of a player bar: high contrast while running, red when low. */
@Composable
private fun ClockBox(clock: ClockDisplay, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (background, textColor) = when {
        clock.isRunning && clock.isLow -> colors.error to colors.onError
        clock.isRunning -> colors.inverseSurface to colors.inverseOnSurface
        else -> colors.surfaceContainerHigh to colors.onSurfaceVariant
    }
    Text(
        text = clock.text,
        modifier = modifier
            .background(background, MaterialTheme.shapes.small)
            .padding(horizontal = Spacing.m, vertical = 6.dp),
        color = textColor,
        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TABULAR_NUMBERS),
        fontWeight = FontWeight.Bold,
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
            .padding(horizontal = Spacing.m, vertical = Spacing.xs),
        color = if (isOver) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (isOver) FontWeight.SemiBold else FontWeight.Normal,
    )
}

/** Bottom bar: screen actions as icon buttons with labels, then the history arrows. */
@Composable
private fun ActionBar(model: GameScreenModel, onHistoryStep: (HistoryStep) -> Unit) {
    var pending by remember { mutableStateOf<GameAction?>(null) }
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            model.actions.forEach { action ->
                ActionButton(
                    action = action,
                    onClick = { if (action.confirmText != null) pending = action else action.onClick() },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center) {
                HistoryArrows(model.shownPly, model.moves.size, onHistoryStep)
            }
        }
    }
    pending?.let { action -> ConfirmDialog(action, onDismiss = { pending = null }) }
}

@Composable
private fun ActionButton(action: GameAction, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (action.enabled) 1f else DISABLED_ALPHA)
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = action.enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(action.icon, contentDescription = null, tint = color)
        Text(action.label, color = color, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

/** Asks before an action that can't be taken back, e.g. "Resign this game?". */
@Composable
private fun ConfirmDialog(action: GameAction, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(action.confirmText.orEmpty()) },
        confirmButton = {
            TextButton(onClick = { onDismiss(); action.onClick() }) { Text(action.label, color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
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
