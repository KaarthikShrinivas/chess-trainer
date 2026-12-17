package com.chesstrainer.app.feature.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.feature.game.HistoryArrows
import com.chesstrainer.app.feature.game.MoveTable
import com.chesstrainer.app.feature.game.MoveTag
import com.chesstrainer.app.feature.game.MoveSoundEffect
import com.chesstrainer.app.feature.game.shownAt
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.theme.AppColors
import com.chesstrainer.core.model.Color
import com.chesstrainer.review.MoveClass
import com.chesstrainer.ui.board.BoardArrow
import com.chesstrainer.ui.board.ChessBoard
import com.chesstrainer.ui.board.SquareBadge
import androidx.compose.ui.graphics.Color as UiColor

private val EVAL_BAR_SPACE = 22.dp

/** About five rows; the list scrolls inside the scrolling panel, so it needs a fixed height. */
private val MOVE_LIST_HEIGHT = 170.dp
private const val LANDSCAPE_BOARD_SHARE = 0.55f
private val BEST_MOVE_ARROW = UiColor(0xCC7DB43A)

/** Game review: analysis progress, then the board with move verdicts, graph and summary. */
@Composable
fun ReviewScreen(viewModel: ReviewViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fullScreen()) {
        ScreenTopBar("Game review", onBack = onBack)
        when (val current = state) {
            ReviewUiState.Loading -> Progress("Loading game...", null)
            is ReviewUiState.Analyzing -> Progress(
                "Analysing position ${current.done} of ${current.total}...",
                current.done.toFloat() / current.total.coerceAtLeast(1),
            )
            is ReviewUiState.Failed -> Failure(current.message, viewModel::retry)
            is ReviewUiState.Ready -> ReadyContent(current, viewModel)
        }
    }
}

@Composable
private fun Progress(text: String, fraction: Float?) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, color = AppColors.TextPrimary)
        if (fraction == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp), color = AppColors.Accent)
        } else {
            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp), color = AppColors.Accent)
        }
        Text("Stockfish checks every move once; the result is saved.", color = AppColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
private fun Failure(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, color = AppColors.TextPrimary)
        Button(onClick = onRetry, modifier = Modifier.padding(top = 12.dp)) { Text("Try again") }
    }
}

@Composable
private fun ReadyContent(state: ReviewUiState.Ready, viewModel: ReviewViewModel) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = maxWidth
        val height = maxHeight
        if (width > height) {
            Row(Modifier.fillMaxSize()) {
                BoardWithBar(state, min(height, width * LANDSCAPE_BOARD_SHARE) - EVAL_BAR_SPACE)
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    ReviewPanel(state, viewModel)
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                BoardWithBar(state, width - EVAL_BAR_SPACE)
                ReviewPanel(state, viewModel)
            }
        }
    }
}

@Composable
private fun BoardWithBar(state: ReviewUiState.Ready, boardSize: Dp) {
    val ply = state.shownPly
    val shown = state.game.shownAt(state.history)
    val moveReview = state.review.moves.getOrNull(ply - 1)
    val eval = state.review.evals[ply]
    MoveSoundEffect(shown.position, shown.lastMove, ply)
    val bestMove = moveReview?.bestMove?.takeIf { moveReview.moveClass.isError }
    Row(verticalAlignment = Alignment.CenterVertically) {
        EvalBar(
            whiteWin = state.review.whiteWinChance(ply),
            label = evalText(eval, whiteToMove = shown.position.sideToMove == Color.WHITE),
            whiteAtBottom = state.orientation == Color.WHITE,
            height = boardSize,
            modifier = Modifier.padding(start = 2.dp, end = 2.dp),
        )
        ChessBoard(
            position = shown.position,
            onSquareTap = {},
            modifier = Modifier.size(boardSize),
            orientation = state.orientation,
            lastMove = shown.lastMove,
            arrows = listOfNotNull(bestMove?.let { BoardArrow(it.from, it.to, BEST_MOVE_ARROW) }),
            badge = moveReview?.let { SquareBadge(it.move.to, it.moveClass.symbol, it.moveClass.color) },
        )
    }
}

@Composable
private fun ReviewPanel(state: ReviewUiState.Ready, viewModel: ReviewViewModel) {
    CoachCard(state)
    NavigationRow(state, viewModel)
    ReviewMoveList(state, viewModel)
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
            .background(AppColors.Surface, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (moveReview == null) {
            val opening = state.review.opening?.let { " Opening: ${it.name}." } ?: ""
            Text("Step through the game with the arrows, or tap the graph.$opening", color = AppColors.TextSecondary)
        } else {
            ClassIcon(moveReview.moveClass, size = 28.dp)
            Column(Modifier.padding(start = 10.dp)) {
                Text(explain(moveReview, state.review.opening), color = AppColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                Text(moveClassLine(moveReview.moveClass, moveReview.accuracy), color = AppColors.TextSecondary, fontSize = 12.sp)
            }
        }
    }
}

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
        IconButton(onClick = viewModel::flipBoard) { Icon(Icons.Filled.Refresh, "Flip board", tint = AppColors.TextPrimary) }
        HistoryArrows(state.shownPly, state.game.ply, viewModel::onHistoryStep)
    }
}

/** Move list with each move's verdict, scrolled to the move on screen. */
@Composable
private fun ReviewMoveList(state: ReviewUiState.Ready, viewModel: ReviewViewModel) {
    val moves = state.review.moves
    MoveTable(
        moves = state.game.sanMoves,
        shownPly = state.shownPly,
        onGoToPly = viewModel::onGoToPly,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).height(MOVE_LIST_HEIGHT),
        tagOf = { ply -> moves.getOrNull(ply - 1)?.moveClass?.let { MoveTag(it.symbol, it.color) } },
    )
}
