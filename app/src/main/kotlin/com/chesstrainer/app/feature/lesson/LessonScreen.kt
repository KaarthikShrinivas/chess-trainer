package com.chesstrainer.app.feature.lesson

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.feature.game.MoveSoundEffect
import com.chesstrainer.app.feature.game.PromotionDialog
import com.chesstrainer.app.settings.LocalBoardTheme
import com.chesstrainer.app.ui.components.RookThinking
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.boardFrame
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.components.panelBoardSize
import com.chesstrainer.app.ui.theme.ChessColors
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.lessons.LessonStep
import com.chesstrainer.ui.board.BoardArrow
import com.chesstrainer.ui.board.ChessBoard

/** Margin around the board. */
private val BOARD_GAP = 4.dp
private val STEP_DOT = 8.dp
private val CURRENT_STEP_DOT = STEP_DOT * 1.5f
private const val ARROW_ALPHA = 0.8f
private const val PENDING_DOT_ALPHA = 0.3f

/** What the lesson screen can ask the app to do. */
class LessonActions(
    val onBack: () -> Unit,
    /** Opens the lesson after this one; null when this is the last lesson. */
    val onNextLesson: (() -> Unit)?,
)

/** A lesson: the board with the step's position, and a panel with instructions and actions. */
@Composable
fun LessonScreen(viewModel: LessonViewModel, actions: LessonActions) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fullScreen()) {
        ScreenTopBar(state.lesson.title, onBack = actions.onBack)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val boardSize = panelBoardSize(
                maxWidth,
                maxHeight,
                horizontalChrome = BOARD_GAP * 2,
                verticalChrome = BOARD_GAP * 2,
            )
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize()) {
                    LessonBoard(state, viewModel, boardSize, Modifier.fillMaxHeight())
                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                        LessonPanel(state, viewModel, actions)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    LessonBoard(state, viewModel, boardSize, Modifier.fillMaxWidth())
                    LessonPanel(state, viewModel, actions)
                }
            }
        }
    }
    if (state.input.pendingPromotion != null) {
        PromotionDialog(state.game.position.sideToMove, viewModel::onPromotionChosen, viewModel::onPromotionCancelled)
    }
}

/** The board, centred in the space given by [modifier]. */
@Composable
private fun LessonBoard(state: LessonUiState, viewModel: LessonViewModel, boardSize: Dp, modifier: Modifier) {
    val game = state.game
    MoveSoundEffect(game.position, game.moves.lastOrNull(), game.ply, isGameOver = game.isOver)
    val arrowColor = MaterialTheme.colorScheme.primary.copy(alpha = ARROW_ALPHA)
    Box(modifier.padding(BOARD_GAP), contentAlignment = Alignment.Center) {
        ChessBoard(
            position = game.position,
            onSquareTap = viewModel::onSquareTap,
            modifier = Modifier.size(boardSize).boardFrame(),
            theme = LocalBoardTheme.current,
            orientation = state.step.orientation,
            selected = state.input.selected,
            legalTargets = state.input.legalTargets,
            lastMove = game.moves.lastOrNull(),
            arrows = state.arrows.map { BoardArrow(it.from, it.to, arrowColor) },
        )
    }
}

@Composable
private fun LessonPanel(state: LessonUiState, viewModel: LessonViewModel, actions: LessonActions) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.s)) {
        if (state.isFinished) {
            FinishedCard(viewModel, actions)
            return@Column
        }
        StepDots(state.stepIndex, state.lesson.steps.size)
        InstructionCard(state)
        StepButtons(state, viewModel)
    }
}

/** One dot per step: done, current, still to come. */
@Composable
private fun StepDots(current: Int, total: Int) {
    val color = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth().padding(vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { index ->
            val dotColor = if (index <= current) color else color.copy(alpha = PENDING_DOT_ALPHA)
            Box(Modifier.size(if (index == current) CURRENT_STEP_DOT else STEP_DOT).background(dotColor, CircleShape))
        }
        Text(
            "Step ${current + 1} of $total",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Spacing.s),
        )
    }
}

/** The step's text, whose turn it is, and feedback on the last move. */
@Composable
private fun InstructionCard(state: LessonUiState) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
            .padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Text(state.step.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        if (state.isOpponentThinking) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RookThinking()
                Text(
                    "Engine is thinking...",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = Spacing.s),
                )
            }
        }
        state.feedback?.let { feedback ->
            Text(feedback.text, color = feedback.tone.color(), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun FeedbackTone.color(): Color = when (this) {
    FeedbackTone.GOOD -> ChessColors.Win
    FeedbackTone.BAD -> ChessColors.Loss
    FeedbackTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** Hint and retry on the left; Next (or Skip while the task is open) on the right. */
@Composable
private fun StepButtons(state: LessonUiState, viewModel: LessonViewModel) {
    val interactive = state.step !is LessonStep.Explain
    Row(
        Modifier.fillMaxWidth().padding(vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (interactive && !state.isStepDone) {
            TextButton(onClick = viewModel::showHint, enabled = state.canMove && !state.hintShown) { Text("Hint") }
        }
        if (interactive) {
            TextButton(onClick = viewModel::retry) {
                Text(
                    if (state.isStepFailed || state.engineError != null) "Try again" else "Restart",
                )
            }
        }
        Box(Modifier.weight(1f))
        val nextLabel = if (state.isLastStep) "Finish" else "Next"
        if (state.isStepDone) {
            Button(onClick = viewModel::next) { Text(nextLabel) }
        } else {
            OutlinedButton(onClick = viewModel::next) { Text("Skip") }
        }
    }
}

/** Shown after the last step. */
@Composable
private fun FinishedCard(viewModel: LessonViewModel, actions: LessonActions) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = Spacing.l)
            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
            .padding(Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Icon(
            Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = ChessColors.Win,
            modifier = Modifier.size(48.dp),
        )
        Text("Lesson complete", style = MaterialTheme.typography.titleLarge)
        val onNext = actions.onNextLesson
        if (onNext != null) Button(onClick = onNext) { Text("Next lesson") }
        OutlinedButton(onClick = viewModel::restart) { Text("Repeat lesson") }
        TextButton(onClick = actions.onBack) { Text("Back to lessons") }
    }
}
