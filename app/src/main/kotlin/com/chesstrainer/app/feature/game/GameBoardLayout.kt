package com.chesstrainer.app.feature.game

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.chesstrainer.app.feature.bots.emblem
import com.chesstrainer.app.feature.review.color
import com.chesstrainer.app.settings.LocalBoardTheme
import com.chesstrainer.app.ui.components.Hairline
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.components.PieceTile
import com.chesstrainer.app.ui.components.RookThinking
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.app.ui.theme.TABULAR_NUMBERS
import com.chesstrainer.core.game.label
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.ui.board.ChessBoard

private const val LANDSCAPE_BOARD_SHARE = 0.56f

private val EMBLEM_SIZE = 44.dp
private val TURN_MARK = 10.dp

/** Height of a player row with name, status and captured pieces: its text lines, and all the rest. */
private val SEAT_TEXT = 43.sp
private val SEAT_REST = 37.dp

/** User input callbacks for a playable board and its move history. */
class BoardCallbacks(
    val onSquareTap: (Square) -> Unit,
    val onPromotionChosen: (PieceType) -> Unit,
    val onPromotionCancelled: () -> Unit,
    val onHistoryStep: (HistoryStep) -> Unit,
    val onGoToPly: (Int) -> Unit,
)

/**
 * Shared game screen: title, players, board, moves and actions.
 * Portrait stacks everything; landscape puts the board left at full height and the panel right,
 * so the board never overflows the screen.
 *
 * @param note short text at the right of the title, such as the time control.
 */
@Composable
fun GameBoardLayout(
    title: String,
    model: GameScreenModel,
    callbacks: BoardCallbacks,
    onBack: () -> Unit,
    note: String? = null,
) {
    GameSoundEffect(model)
    Column(Modifier.fullScreen()) {
        ScreenTopBar(title, onBack = onBack) { note?.let { MutedText(it) } }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (maxWidth > maxHeight) {
                LandscapeLayout(model, callbacks, min(maxHeight, maxWidth * LANDSCAPE_BOARD_SHARE))
            } else {
                PortraitLayout(model, callbacks)
            }
            // Over the whole screen, not the board: the board can be small next to large text.
            GameOverCard(model.gameOver.takeIf { model.isLive })
        }
    }
    if (model.input.pendingPromotion != null) {
        PromotionDialog(model.position.sideToMove, callbacks.onPromotionChosen, callbacks.onPromotionCancelled)
    }
}

/** The board between the players, as large as fits; moves and actions at the bottom. */
@Composable
private fun PortraitLayout(model: GameScreenModel, callbacks: BoardCallbacks) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Seat(model.topPlayer)
            BoxWithConstraints(Modifier.weight(1f, fill = false)) {
                Board(model, callbacks.onSquareTap, min(maxWidth, maxHeight))
            }
            Seat(model.bottomPlayer, status = model.statusLine())
        }
        Hairline()
        MoveStrip(
            moves = model.moves,
            shownPly = model.shownPly,
            onGoToPly = callbacks.onGoToPly,
            numbering = model.numbering,
        )
        Hairline()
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
            Seat(model.topPlayer)
            Hairline()
            MoveTable(model.moves, model.shownPly, callbacks.onGoToPly, Modifier.weight(1f), model.numbering)
            Hairline()
            Seat(model.bottomPlayer, status = model.statusLine())
            Hairline()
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
        theme = LocalBoardTheme.current,
        orientation = model.orientation,
        selected = model.input.selected,
        legalTargets = model.input.legalTargets,
        lastMove = model.lastMove,
    )
}

/** A player's row: who they are on the left, their clock on the right. [status] replaces the subtitle. */
@Composable
private fun Seat(player: PlayerInfo, status: String? = player.subtitle) {
    // Always as tall as with captured pieces, so the board stays put when the first one falls.
    val height = with(LocalDensity.current) { SEAT_TEXT.toDp() } + SEAT_REST
    Row(
        Modifier.fillMaxWidth().heightIn(min = height).padding(horizontal = Spacing.edge, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        player.emblem?.let {
            PieceTile(it, isDark = it.color == Color.BLACK, EMBLEM_SIZE, Modifier.padding(end = Spacing.m))
        }
        Column(Modifier.weight(1f)) {
            Text(
                player.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            status?.let { MutedText(it, style = MaterialTheme.typography.bodySmall) }
            if (player.captured.pieces.isNotEmpty()) {
                CapturedPiecesRow(player.captured, Modifier.padding(top = Spacing.xs))
            }
        }
        when {
            player.isThinking -> RookThinking()

            player.isToMove && player.clock == null -> Box(
                Modifier.size(TURN_MARK).background(MaterialTheme.colorScheme.primary),
            )
        }
        player.clock?.let { Clock(it, Modifier.padding(start = Spacing.m)) }
    }
}

/** Large plain time: strong while it runs, quiet while it waits, red when it is nearly gone. */
@Composable
private fun Clock(clock: ClockDisplay, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = clockText(clock.text),
        modifier = modifier,
        color = when {
            clock.isLow -> colors.error
            clock.isRunning -> colors.onSurface
            else -> colors.onSurfaceVariant
        },
        style = MaterialTheme.typography.displaySmall,
        fontWeight = if (clock.isRunning) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = 1,
    )
}

/** Digits of equal width, so the time doesn't jitter; the marks between them keep their narrow width. */
private fun clockText(time: String): AnnotatedString = buildAnnotatedString {
    time.forEach { char ->
        if (char.isDigit()) {
            withStyle(SpanStyle(fontFeatureSettings = TABULAR_NUMBERS)) { append(char) }
        } else {
            append(
                char,
            )
        }
    }
}

/** What can be done on this screen, in words, then the history arrows. */
@Composable
private fun ActionBar(model: GameScreenModel, onHistoryStep: (HistoryStep) -> Unit) {
    var pending by remember { mutableStateOf<GameAction?>(null) }
    Row(
        Modifier.fillMaxWidth().padding(start = Spacing.s, end = Spacing.s, top = Spacing.xs, bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
            model.actions.forEach { action ->
                TextButton(
                    onClick = { if (action.confirmText != null) pending = action else action.onClick() },
                    enabled = action.enabled,
                    contentPadding = PaddingValues(horizontal = Spacing.m),
                ) { Text(action.label, style = MaterialTheme.typography.labelLarge) }
            }
        }
        HistoryArrows(model.shownPly, model.moves.size, onHistoryStep)
    }
    pending?.let { action -> ConfirmDialog(action, onDismiss = { pending = null }) }
}

/** Asks before an action that can't be taken back, e.g. "Resign this game?". */
@Composable
private fun ConfirmDialog(action: GameAction, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(action.confirmText.orEmpty()) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                action.onClick()
            }) {
                Text(
                    action.label,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
