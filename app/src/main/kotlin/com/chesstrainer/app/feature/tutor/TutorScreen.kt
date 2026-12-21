package com.chesstrainer.app.feature.tutor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.feature.game.MoveSoundEffect
import com.chesstrainer.app.feature.game.PromotionDialog
import com.chesstrainer.app.settings.LocalBoardTheme
import com.chesstrainer.app.ui.components.RookLoader
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.boardFrame
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.panelBoardSize
import com.chesstrainer.app.ui.theme.ChessColors
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.ui.board.BoardArrow
import com.chesstrainer.ui.board.ChessBoard
import com.chesstrainer.core.model.Color as ChessColor

private val BOARD_GAP = 4.dp
private val LOADER_MAX_WIDTH = 420.dp
private val DONE_ICON = 48.dp
private const val ARROW_ALPHA = 0.85f

/** What the tutor screen can ask the app to do. */
class TutorActions(
    val onBack: () -> Unit,
    val onOpenLesson: (lessonId: String) -> Unit,
    /** Title of a lesson by id; null when the lesson does not exist. */
    val lessonTitle: (lessonId: String) -> String?,
    /** Opens in-depth training for the moment at this index. */
    val onTrain: (momentIndex: Int) -> Unit = {},
)

/** The post-game tutor: board on one side, the coach's panel on the other (or below). */
@Composable
fun TutorScreen(viewModel: TutorViewModel, actions: TutorActions) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fullScreen()) {
        ScreenTopBar("Tutor", onBack = actions.onBack)
        when (val current = state) {
            TutorUiState.Loading -> CenteredLoader("Loading game...", null)

            is TutorUiState.ChooseSide -> SideChooser(current, viewModel::chooseSide)

            TutorUiState.Queued -> CenteredLoader(
                "Waiting for another game's analysis to finish...",
                null,
                actions.onBack,
            )

            is TutorUiState.Reviewing -> CenteredLoader(
                "Reviewing move ${current.done} of ${current.total}...",
                current.done.toFloat() / current.total.coerceAtLeast(1),
                actions.onBack,
            )

            is TutorUiState.Studying -> CenteredLoader(
                "The coach is studying moment ${(current.done + 1).coerceAtMost(current.total)} of ${current.total} in depth...",
                current.done.toFloat() / current.total.coerceAtLeast(1),
                actions.onBack,
            )

            is TutorUiState.Failed -> CenteredMessage(current.message, "Try again", viewModel::retry)

            TutorUiState.CleanGame -> CenteredMessage(
                "No big mistakes in this game. Well played! Keep it up in the next one.",
                "Back",
                actions.onBack,
            )

            is TutorUiState.Session -> SessionContent(current, viewModel, actions)
        }
    }
}

/** Progress, with a "Come back later" button when the work carries on in the background ([onLeave] set). */
@Composable
private fun CenteredLoader(text: String, fraction: Float?, onLeave: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        RookLoader(progress = fraction, modifier = Modifier.padding(top = Spacing.m).widthIn(max = LOADER_MAX_WIDTH))
        if (onLeave != null) {
            Text(
                "This keeps running in the background. Come back any time from Game review.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = Spacing.l),
            )
            OutlinedButton(onClick = onLeave, modifier = Modifier.padding(top = Spacing.s)) { Text("Come back later") }
        }
    }
}

/** Asks which side the player had, for imported games where it is not known. */
@Composable
private fun SideChooser(state: TutorUiState.ChooseSide, onChoose: (ChessColor) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Which side were you?",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            "The coach will go through your moves. Tip: save your chess.com username in Import and this is picked for you.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Spacing.s),
        )
        Button(onClick = { onChoose(ChessColor.WHITE) }, modifier = Modifier.padding(top = Spacing.l)) {
            Text("White (${state.white})", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(onClick = { onChoose(ChessColor.BLACK) }, modifier = Modifier.padding(top = Spacing.s)) {
            Text("Black (${state.black})", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CenteredMessage(text: String, buttonLabel: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(Spacing.xl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        Button(onClick = onClick, modifier = Modifier.padding(top = Spacing.l)) { Text(buttonLabel) }
    }
}

/** Board and panel, side by side in landscape and stacked in portrait. */
@Composable
private fun SessionContent(state: TutorUiState.Session, viewModel: TutorViewModel, actions: TutorActions) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val boardSize = panelBoardSize(
            maxWidth,
            maxHeight,
            horizontalChrome = BOARD_GAP * 2,
            verticalChrome = BOARD_GAP * 2,
        )
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize()) {
                TutorBoard(state, viewModel, boardSize, Modifier.fillMaxHeight())
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    TutorPanel(state, viewModel, actions)
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                TutorBoard(state, viewModel, boardSize, Modifier.fillMaxWidth())
                TutorPanel(state, viewModel, actions)
            }
        }
    }
    if (state.input.pendingPromotion != null) {
        PromotionDialog(state.boardPosition.sideToMove, viewModel::onPromotionChosen, viewModel::onPromotionCancelled)
    }
}

@Composable
private fun TutorBoard(state: TutorUiState.Session, viewModel: TutorViewModel, boardSize: Dp, modifier: Modifier) {
    val lineStep = (state.phase as? MomentPhase.Explained)?.lineStep ?: 0
    MoveSoundEffect(state.boardPosition, state.boardLastMove, lineStep, isGameOver = false)
    Box(modifier.padding(BOARD_GAP), contentAlignment = Alignment.Center) {
        ChessBoard(
            position = state.boardPosition,
            onSquareTap = viewModel::onSquareTap,
            modifier = Modifier.size(boardSize).boardFrame(),
            theme = LocalBoardTheme.current,
            orientation = state.orientation,
            selected = state.input.selected,
            legalTargets = state.input.legalTargets,
            lastMove = state.boardLastMove,
            arrows = boardArrows(state),
        )
    }
}

/** At the start of the explanation: your move in red, the best move in green. Then the next move of the line. */
@Composable
private fun boardArrows(state: TutorUiState.Session): List<BoardArrow> {
    val explained = state.phase as? MomentPhase.Explained ?: return emptyList()
    val moment = state.current.moment
    if (explained.lineStep == 0) {
        val played = moment.review.move
        val best = moment.bestMove
        return listOf(
            BoardArrow(played.from, played.to, ChessColors.Loss.copy(alpha = ARROW_ALPHA)),
            BoardArrow(best.from, best.to, ChessColors.Win.copy(alpha = ARROW_ALPHA)),
        )
    }
    val nextMove = moment.best.moves.getOrNull(explained.lineStep) ?: return emptyList()
    return listOf(BoardArrow(nextMove.from, nextMove.to, MaterialTheme.colorScheme.primary.copy(alpha = ARROW_ALPHA)))
}

@Composable
private fun TutorPanel(state: TutorUiState.Session, viewModel: TutorViewModel, actions: TutorActions) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        if (state.isFinished) {
            SummaryCard(state, viewModel, actions)
            return@Column
        }
        LessonModeSwitch(state.inDepth, viewModel::setInDepth)
        Text(
            "Key moment ${state.index + 1} of ${state.lessons.size}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when (val phase = state.phase) {
            is MomentPhase.Quiz -> {
                QuizCard(state.current, phase)
                QuizButtons(phase, viewModel)
            }

            is MomentPhase.Explained -> {
                ExplanationCard(state.current, phase)
                LinePlayer(state.current, phase, onStep = viewModel::stepLine)
                SpotCard(state.current.spot)
                if (state.inDepth) {
                    TheoryPanel(state.current, onTrain = { actions.onTrain(state.index) })
                } else {
                    PatternCard(state.current.notes, actions)
                }
                Button(onClick = viewModel::next, modifier = Modifier.align(Alignment.End)) {
                    Text(if (state.isLastMoment) "See summary" else "Next moment")
                }
            }
        }
    }
}

@Composable
private fun QuizButtons(phase: MomentPhase.Quiz, viewModel: TutorViewModel) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = viewModel::showHint, enabled = !phase.hintShown) { Text("Hint") }
        Box(Modifier.weight(1f))
        OutlinedButton(onClick = viewModel::reveal) { Text("Show answer") }
    }
}

/** Shown after the last moment: the patterns to practise. */
@Composable
private fun SummaryCard(state: TutorUiState.Session, viewModel: TutorViewModel, actions: TutorActions) {
    CoachSurface {
        Icon(
            Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = ChessColors.Win,
            modifier = Modifier.size(DONE_ICON).align(Alignment.CenterHorizontally),
        )
        Text(
            "Session complete",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        state.advice.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        Text("Patterns and plans from this game:", style = MaterialTheme.typography.titleSmall)
        state.summary.forEach { count ->
            val times = if (count.count == 1) "once" else "${count.count} times"
            Text("• ${count.guide.name} ($times): ${count.guide.idea}", style = MaterialTheme.typography.bodyMedium)
            PractiseButton(count.guide.lessonId, actions)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            OutlinedButton(onClick = viewModel::restart) { Text("Go through again") }
            Button(onClick = actions.onBack) { Text("Done") }
        }
    }
}
