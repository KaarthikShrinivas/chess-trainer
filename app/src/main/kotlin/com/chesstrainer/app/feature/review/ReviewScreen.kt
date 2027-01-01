package com.chesstrainer.app.feature.review

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.feature.game.HistoryArrows
import com.chesstrainer.app.feature.game.MoveNumbering
import com.chesstrainer.app.feature.game.MoveSoundEffect
import com.chesstrainer.app.feature.game.MoveStrip
import com.chesstrainer.app.feature.game.MoveTag
import com.chesstrainer.app.feature.game.shownAt
import com.chesstrainer.app.feature.games.opponentName
import com.chesstrainer.app.feature.games.resultTitle
import com.chesstrainer.app.settings.LocalBoardTheme
import com.chesstrainer.app.ui.components.BoardPanelLayout
import com.chesstrainer.app.ui.components.Figure
import com.chesstrainer.app.ui.components.Hairline
import com.chesstrainer.app.ui.components.MessageScreen
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.components.PrimaryButton
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SecondaryButton
import com.chesstrainer.app.ui.components.Section
import com.chesstrainer.app.ui.components.TextLink
import com.chesstrainer.app.ui.components.WaitingScreen
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.theme.ChessColors
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.notation.San
import com.chesstrainer.gamestore.StoredGame
import com.chesstrainer.review.MoveReview
import com.chesstrainer.ui.board.BoardArrow
import com.chesstrainer.ui.board.ChessBoard
import com.chesstrainer.ui.board.SquareBadge
import kotlinx.coroutines.launch
import com.chesstrainer.core.model.Color as ChessColor

/** Arrows are slightly see-through, so the pieces under them stay readable. */
private const val ARROW_ALPHA = 0.85f

/** Game review: analysis progress, then the board with the verdict on each move and the game's key moments. */
@Composable
fun ReviewScreen(viewModel: ReviewViewModel, onBack: () -> Unit, onOpenTutor: () -> Unit = {}) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val ready = state as? ReviewUiState.Ready
    Column(Modifier.fullScreen()) {
        ScreenTopBar(ready?.stored?.resultTitle() ?: "Game review", onBack = onBack) {
            ready?.let { MutedText(scoreText(it.stored)) }
        }
        when (val current = state) {
            ReviewUiState.Loading -> WaitingScreen("Opening the game.", progress = null)

            is ReviewUiState.Analyzing -> WaitingScreen(
                "Looking at position ${current.done} of ${current.total}.",
                progress = current.done.toFloat() / current.total.coerceAtLeast(1),
                note = "Every move is checked deeply, so this takes a minute or two. " +
                    "It keeps running if you leave, and the review is saved when it finishes.",
                onLeave = onBack,
            )

            is ReviewUiState.Failed -> MessageScreen(current.message, "Try again", viewModel::retry)

            is ReviewUiState.Ready -> ReadyContent(current, viewModel, onOpenTutor)
        }
    }
}

/** "1 to 0", the user's score first (White's when the side is unknown); empty for an unfinished game. */
private fun scoreText(game: StoredGame): String = when (game.result) {
    GameResult.DRAW -> "½ to ½"
    GameResult.UNKNOWN -> ""
    GameResult.winFor(game.info.userColor ?: ChessColor.WHITE) -> "1 to 0"
    else -> "0 to 1"
}

@Composable
private fun ReadyContent(state: ReviewUiState.Ready, viewModel: ReviewViewModel, onOpenTutor: () -> Unit) {
    var showsAllMoves by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    fun showBoard() {
        scope.launch { scroll.animateScrollTo(0) }
    }
    BoardPanelLayout(
        board = { size -> BoardWithBar(state, size) },
        boardChrome = EVAL_BAR_HEIGHT,
        scroll = scroll,
        panel = {
            VerdictRow(state, viewModel)
            if (showsAllMoves) AllMoves(state, viewModel)
            GameFigures(state, viewModel::onGoToPly)
            MomentList(state) { ply ->
                viewModel.onGoToPly(ply)
                showBoard()
            }
        },
        actions = {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                PrimaryButton("Go through it", onOpenTutor, Modifier.weight(1f))
                SecondaryButton(
                    if (showsAllMoves) "Hide moves" else "All moves",
                    onClick = {
                        showsAllMoves = !showsAllMoves
                        showBoard()
                    },
                )
            }
        },
    )
}

/** The board with a thin evaluation bar under it. */
@Composable
private fun BoardWithBar(state: ReviewUiState.Ready, boardSize: Dp) {
    val ply = state.shownPly
    val shown = state.game.shownAt(state.history)
    val moveReview = state.review.moves.getOrNull(ply - 1)
    MoveSoundEffect(shown.position, shown.lastMove, ply)
    Column(Modifier.width(boardSize)) {
        ChessBoard(
            position = shown.position,
            onSquareTap = {},
            modifier = Modifier.size(boardSize),
            theme = LocalBoardTheme.current,
            orientation = state.orientation,
            lastMove = shown.lastMove,
            arrows = listOfNotNull(
                // The engine's choice before this move, whenever the player chose differently.
                moveReview?.bestMove?.takeIf { it != moveReview.move }?.let { arrow(it, ChessColors.Good) },
                bestMoveNow(state).takeIf { state.showBestNow }?.let { arrow(it, ChessColors.BestNow) },
            ),
            badge = moveReview?.let { SquareBadge(it.move.to, it.moveClass.symbol, it.moveClass.color) },
        )
        EvalBar(
            whiteWin = state.review.whiteWinChance(ply),
            description = "Evaluation ${evalNow(state)}",
        )
    }
}

private fun arrow(move: Move, color: Color) = BoardArrow(move.from, move.to, color.copy(alpha = ARROW_ALPHA))

/** The engine's best move in the position on screen; null at the end of the game. */
private fun bestMoveNow(state: ReviewUiState.Ready): Move? {
    val position = state.game.positionAt(state.shownPly)
    return state.review.evals.getOrNull(state.shownPly)?.best?.takeIf { position.isLegal(it) }
}

internal fun nextBestText(state: ReviewUiState.Ready): String? {
    val best = bestMoveNow(state) ?: return null
    return "Best move now: ${San.write(state.game.positionAt(state.shownPly), best)}"
}

private fun evalNow(state: ReviewUiState.Ready): String {
    val whiteToMove = state.game.positionAt(state.shownPly).sideToMove == ChessColor.WHITE
    return evalText(state.review.evals[state.shownPly], whiteToMove)
}

/** What the move on screen was worth, with the arrows that step through the game. */
@Composable
private fun VerdictRow(state: ReviewUiState.Ready, viewModel: ReviewViewModel) {
    val move = state.review.moves.getOrNull(state.shownPly - 1)
    Row(
        Modifier.fillMaxWidth().padding(start = Spacing.edge, end = Spacing.s, top = Spacing.m, bottom = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (move == null) {
                Text("Start of the game", style = MaterialTheme.typography.titleMedium)
                state.review.opening?.let { MutedText(it.name) }
            } else {
                VerdictTitle(state, move)
                MutedText(verdictDetail(move, state.review.opening))
            }
            MutedText(listOfNotNull(nextBestText(state), "Evaluation ${evalNow(state)}").joinToString(". "))
        }
        HistoryArrows(state.shownPly, state.game.ply, viewModel::onHistoryStep)
    }
}

@Composable
private fun VerdictTitle(state: ReviewUiState.Ready, move: MoveReview) {
    val numbering = MoveNumbering.of(state.game.startPosition)
    val color = move.moveClass.textColor()
    Text(
        buildAnnotatedString {
            append("${numbering.prefix(move.ply).trim()} ${move.san} ")
            withStyle(SpanStyle(color = color)) { append(move.moveClass.verdict) }
        },
        style = MaterialTheme.typography.titleMedium,
    )
}

/** Every move with its verdict, the board options, and how many moves of each class were played. */
@Composable
private fun AllMoves(state: ReviewUiState.Ready, viewModel: ReviewViewModel) {
    val moves = state.review.moves
    Hairline()
    MoveStrip(
        moves = state.game.sanMoves,
        shownPly = state.shownPly,
        onGoToPly = viewModel::onGoToPly,
        tagOf = { ply -> moves.getOrNull(ply - 1)?.moveClass?.let { MoveTag(it.symbol, it.color) } },
        numbering = MoveNumbering.of(state.game.startPosition),
    )
    Hairline()
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.edge, vertical = Spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        TextLink("Flip board", viewModel::flipBoard)
        TextLink(if (state.showBestNow) "Hide best move now" else "Show best move now", viewModel::toggleBestNow)
    }
    ClassTable(state.review, state.stored.info)
}

/** Accuracy for both players and the course of the game. */
@Composable
private fun GameFigures(state: ReviewUiState.Ready, onGoToPly: (Int) -> Unit) {
    val info = state.stored.info
    val own = info.userColor ?: ChessColor.WHITE
    Column(Modifier.padding(horizontal = Spacing.edge)) {
        Hairline()
        Row(
            Modifier.padding(vertical = Spacing.l),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            val ownLabel = if (info.userColor == null) info.white else "Your accuracy"
            Figure(accuracyText(state.review.accuracy(own)), ownLabel)
            Figure(accuracyText(state.review.accuracy(own.opposite)), info.opponentName(own), isQuiet = true)
        }
        EvalGraph(state.review, state.shownPly, onGoToPly)
        Spacer(Modifier.height(Spacing.l))
    }
}

/** The moves worth going back to; tapping one shows it on the board. */
@Composable
private fun MomentList(state: ReviewUiState.Ready, onOpen: (ply: Int) -> Unit) {
    val moments = remember(state.review, state.stored.info) { reviewMoments(state.review, state.stored.info.userColor) }
    if (moments.isEmpty()) return
    val numbering = MoveNumbering.of(state.game.startPosition)
    Section("Moments worth a look") {
        moments.forEach { move ->
            Hairline()
            MomentRow(numbering.prefix(move.ply).trim(), move) { onOpen(move.ply) }
        }
    }
}

@Composable
private fun MomentRow(number: String, move: MoveReview, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Normal)) {
                    append("$number ")
                }
                append(move.san)
            },
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(MOMENT_MOVE_SHARE),
        )
        Text(
            momentText(move),
            style = MaterialTheme.typography.bodyMedium,
            color = move.moveClass.textColor(),
            modifier = Modifier.weight(1f - MOMENT_MOVE_SHARE),
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Share of a moment row's width for the move itself. */
private const val MOMENT_MOVE_SHARE = 0.36f
