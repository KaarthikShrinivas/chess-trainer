package com.chesstrainer.app.feature.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.feature.game.HistoryArrows
import com.chesstrainer.app.feature.game.MoveNumbering
import com.chesstrainer.app.feature.game.MoveSoundEffect
import com.chesstrainer.app.feature.game.MoveStrip
import com.chesstrainer.app.feature.game.MoveTag
import com.chesstrainer.app.feature.game.shownAt
import com.chesstrainer.app.settings.LocalBoardTheme
import com.chesstrainer.app.ui.components.RookLoader
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.boardFrame
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.theme.ChessColors
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.notation.San
import com.chesstrainer.review.MoveClass
import com.chesstrainer.ui.board.BoardArrow
import com.chesstrainer.ui.board.ChessBoard
import com.chesstrainer.ui.board.SquareBadge

/** The engine's suggestion is drawn in the "best move" colour, slightly see-through. */
private const val BEST_MOVE_ARROW_ALPHA = 0.8f

/** Game review: analysis progress, then the board with move verdicts, graph and summary. */
@Composable
fun ReviewScreen(viewModel: ReviewViewModel, onBack: () -> Unit, onOpenTutor: () -> Unit = {}) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fullScreen()) {
        ScreenTopBar("Game review", onBack = onBack) {
            if (state is ReviewUiState.Ready) {
                TextButton(onClick = onOpenTutor) {
                    Icon(Icons.Filled.School, contentDescription = null)
                    Text("Tutor", modifier = Modifier.padding(start = Spacing.s))
                }
            }
        }
        when (val current = state) {
            ReviewUiState.Loading -> Progress("Loading game...", null)

            is ReviewUiState.Analyzing -> Progress(
                "Analysing position ${current.done} of ${current.total}...",
                current.done.toFloat() / current.total.coerceAtLeast(1),
                onLeave = onBack,
            )

            is ReviewUiState.Failed -> Failure(current.message, viewModel::retry)

            is ReviewUiState.Ready -> ReadyContent(current, viewModel)
        }
    }
}

@Composable
private fun Progress(text: String, fraction: Float?, onLeave: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, color = MaterialTheme.colorScheme.onSurface)
        RookLoader(progress = fraction, modifier = Modifier.padding(top = 12.dp).widthIn(max = 420.dp))
        Text(
            if (onLeave == null) {
                "Stockfish checks every move once; the result is saved."
            } else {
                "Stockfish checks every move deeply, so this takes a minute or two. " +
                    "It keeps running if you leave; the review is saved when it finishes."
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
        if (onLeave != null) {
            OutlinedButton(onClick = onLeave, modifier = Modifier.padding(top = Spacing.l)) { Text("Come back later") }
        }
    }
}

@Composable
private fun Failure(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, color = MaterialTheme.colorScheme.onSurface)
        Button(onClick = onRetry, modifier = Modifier.padding(top = 12.dp)) { Text("Try again") }
    }
}

@Composable
private fun ReadyContent(state: ReviewUiState.Ready, viewModel: ReviewViewModel) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val boardSize = reviewBoardSize(maxWidth, maxHeight)
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize()) {
                BoardWithBar(state, boardSize, Modifier.fillMaxHeight())
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    ReviewPanel(state, viewModel)
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                BoardWithBar(state, boardSize, Modifier.fillMaxWidth())
                ReviewPanel(state, viewModel)
            }
        }
    }
}

/** Eval bar and board, centred in the space given by [modifier]. */
@Composable
private fun BoardWithBar(state: ReviewUiState.Ready, boardSize: Dp, modifier: Modifier) {
    val ply = state.shownPly
    val shown = state.game.shownAt(state.history)
    val moveReview = state.review.moves.getOrNull(ply - 1)
    val eval = state.review.evals[ply]
    MoveSoundEffect(shown.position, shown.lastMove, ply)
    // The engine's choice in the position before this move, whenever the player chose differently.
    val bestMove = moveReview?.bestMove?.takeIf { it != moveReview.move }
    Row(
        modifier.padding(REVIEW_GAP),
        horizontalArrangement = Arrangement.spacedBy(REVIEW_GAP, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EvalBar(
            whiteWin = state.review.whiteWinChance(ply),
            label = evalBarText(eval, whiteToMove = shown.position.sideToMove == Color.WHITE),
            whiteAtBottom = state.orientation == Color.WHITE,
            height = boardSize,
        )
        ChessBoard(
            position = shown.position,
            onSquareTap = {},
            modifier = Modifier.size(boardSize).boardFrame(),
            theme = LocalBoardTheme.current,
            orientation = state.orientation,
            lastMove = shown.lastMove,
            arrows = listOfNotNull(
                bestMove?.let { BoardArrow(it.from, it.to, MoveClass.BEST.color.copy(alpha = BEST_MOVE_ARROW_ALPHA)) },
                nextBestMove(state)?.let {
                    BoardArrow(
                        it.from,
                        it.to,
                        ChessColors.BestNow.copy(alpha = BEST_MOVE_ARROW_ALPHA),
                    )
                },
            ),
            badge = moveReview?.let { SquareBadge(it.move.to, it.moveClass.symbol, it.moveClass.color) },
        )
    }
}

@Composable
private fun ReviewPanel(state: ReviewUiState.Ready, viewModel: ReviewViewModel) {
    CoachCard(state)
    NavigationRow(state, viewModel)
    ReviewMoveStrip(state, viewModel)
    EvalGraph(state.review, state.shownPly, viewModel::onGoToPly, Modifier.padding(horizontal = 12.dp))
    ReviewSummary(state.review, state.stored.info)
}

/** The verdict on the move on screen, like a coach's comment. */
@Composable
private fun CoachCard(state: ReviewUiState.Ready) {
    val moveReview = state.review.moves.getOrNull(state.shownPly - 1)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .heightIn(min = 56.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (moveReview == null) {
            val opening = state.review.opening?.let { " Opening: ${it.name}." } ?: ""
            Column {
                Text(
                    "Step through the game with the arrows, or tap the graph.$opening",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NextBestLine(state)
            }
        } else {
            ClassIcon(moveReview.moveClass, size = 28.dp)
            Column(Modifier.padding(start = 10.dp)) {
                Text(
                    explain(moveReview, state.review.opening),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    moveClassLine(moveReview.moveClass, moveReview.accuracy),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                NextBestLine(state)
            }
        }
    }
}

/** The engine's best move in the position on screen, so every position shows its best continuation. */
@Composable
private fun NextBestLine(state: ReviewUiState.Ready) {
    val text = nextBestText(state) ?: return
    Text(text, color = ChessColors.BestNow, style = MaterialTheme.typography.bodySmall)
}

internal fun nextBestText(state: ReviewUiState.Ready): String? {
    val position = state.game.positionAt(state.shownPly)
    val best = bestMoveNow(state) ?: return null
    return "Best move now: ${San.write(position, best)}"
}

/** The engine's best move in the position on screen; null at the end of the game. */
private fun bestMoveNow(state: ReviewUiState.Ready): Move? {
    val ply = state.shownPly
    val position = state.game.positionAt(ply)
    return state.review.evals.getOrNull(ply)?.best?.takeIf { position.isLegal(it) }
}

/** The best-move-now arrow, only while the player has it switched on. */
private fun nextBestMove(state: ReviewUiState.Ready): Move? = if (state.showBestNow) bestMoveNow(state) else null

private fun moveClassLine(moveClass: MoveClass, accuracy: Double): String =
    "${moveClass.label} · move accuracy ${accuracy.toInt()}%"

/** Flip on the left, history arrows on the right (tap: one move, hold: start or end). */
@Composable
private fun NavigationRow(state: ReviewUiState.Ready, viewModel: ReviewViewModel) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = viewModel::flipBoard) { Icon(Icons.Filled.SwapVert, "Flip board") }
        IconToggleButton(checked = state.showBestNow, onCheckedChange = { viewModel.toggleBestNow() }) {
            Icon(
                if (state.showBestNow) Icons.Filled.Lightbulb else Icons.Outlined.Lightbulb,
                contentDescription = if (state.showBestNow) "Hide best move arrow" else "Show best move arrow",
            )
        }
        HistoryArrows(state.shownPly, state.game.ply, viewModel::onHistoryStep)
    }
}

/** One-line move strip with each move's verdict, scrolled to the move on screen. */
@Composable
private fun ReviewMoveStrip(state: ReviewUiState.Ready, viewModel: ReviewViewModel) {
    val moves = state.review.moves
    MoveStrip(
        moves = state.game.sanMoves,
        shownPly = state.shownPly,
        onGoToPly = viewModel::onGoToPly,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        tagOf = { ply -> moves.getOrNull(ply - 1)?.moveClass?.let { MoveTag(it.symbol, it.color) } },
        numbering = MoveNumbering.of(state.game.startPosition),
    )
}
