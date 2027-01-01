package com.chesstrainer.app.feature.lesson

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.feature.game.MoveSoundEffect
import com.chesstrainer.app.feature.game.PromotionDialog
import com.chesstrainer.app.settings.LocalBoardTheme
import com.chesstrainer.app.ui.components.BoardPanelLayout
import com.chesstrainer.app.ui.components.CoachText
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.components.PrimaryButton
import com.chesstrainer.app.ui.components.RookThinking
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SecondaryButton
import com.chesstrainer.app.ui.components.StepSquares
import com.chesstrainer.app.ui.components.TextLink
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.theme.ChessColors
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.lessons.LessonStep
import com.chesstrainer.ui.board.BoardArrow
import com.chesstrainer.ui.board.ChessBoard
import kotlinx.coroutines.flow.map

private const val ARROW_ALPHA = 0.85f

/** What the lesson screen can ask the app to do. */
class LessonActions(
    val onBack: () -> Unit,
    /** Opens the lesson after this one; null when this is the last lesson. */
    val onNextLesson: (() -> Unit)?,
)

/** A lesson: the board with the step's position, the coach's text below and the actions at the bottom. */
@Composable
fun LessonScreen(viewModel: LessonViewModel, actions: LessonActions) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fullScreen()) {
        ScreenTopBar(state.lesson.title, onBack = actions.onBack) {
            if (!state.isFinished) StepSquares(state.stepIndex, state.lesson.steps.size)
        }
        BoardPanelLayout(
            board = { size -> LessonBoard(state, viewModel, size) },
            scroll = key(state.stepIndex, state.isFinished) { rememberScrollState() },
            panel = { if (state.isFinished) FinishedText(state) else Instructions(state) },
            actions = {
                if (state.isFinished) FinishedButtons(viewModel, actions) else StepButtons(state, viewModel)
            },
        )
    }
    if (state.input.pendingPromotion != null) {
        PromotionDialog(state.game.position.sideToMove, viewModel::onPromotionChosen, viewModel::onPromotionCancelled)
    }
}

@Composable
private fun LessonBoard(state: LessonUiState, viewModel: LessonViewModel, boardSize: Dp) {
    val game = state.game
    MoveSoundEffect(game.position, game.moves.lastOrNull(), game.ply, isGameOver = game.isOver)
    val arrowColor = ChessColors.Good.copy(alpha = ARROW_ALPHA)
    ChessBoard(
        position = game.position,
        onSquareTap = viewModel::onSquareTap,
        modifier = Modifier.size(boardSize),
        theme = LocalBoardTheme.current,
        orientation = state.step.orientation,
        selected = state.input.selected,
        legalTargets = state.input.legalTargets,
        lastMove = game.moves.lastOrNull(),
        arrows = state.arrows.map { BoardArrow(it.from, it.to, arrowColor) },
    )
}

/** The step's text and feedback on the last move. */
@Composable
private fun Instructions(state: LessonUiState) {
    Column(Modifier.fillMaxWidth().padding(Spacing.edge), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        CoachText(state.step.text)
        if (state.isOpponentThinking) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RookThinking()
                MutedText("Your opponent is thinking", Modifier.padding(start = Spacing.s))
            }
        }
        state.feedback?.let { Text(it.text, color = it.tone.color(), style = MaterialTheme.typography.titleSmall) }
    }
}

@Composable
private fun FeedbackTone.color(): Color = when (this) {
    FeedbackTone.GOOD -> MaterialTheme.colorScheme.tertiary
    FeedbackTone.BAD -> MaterialTheme.colorScheme.error
    FeedbackTone.NEUTRAL -> MaterialTheme.colorScheme.onSurface
}

/** The main action first: Next once the step is done, Hint while it is open. Then retry and skip. */
@Composable
private fun StepButtons(state: LessonUiState, viewModel: LessonViewModel) {
    val isExercise = state.step !is LessonStep.Explain
    val needsRetry = state.isStepFailed || state.engineError != null
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isExercise) TextLink(if (needsRetry) "Try again" else "Restart", viewModel::retry)
        if (!state.isStepDone) TextLink("Skip", viewModel::next)
        val main = Modifier.weight(1f)
        if (state.isStepDone) {
            PrimaryButton(if (state.isLastStep) "Finish" else "Next", viewModel::next, main)
        } else {
            SecondaryButton("Hint", viewModel::showHint, main, enabled = state.canMove && !state.hintShown)
        }
    }
}

@Composable
private fun FinishedText(state: LessonUiState) {
    Column(Modifier.fillMaxWidth().padding(Spacing.edge), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text("Lesson done", style = MaterialTheme.typography.titleLarge)
        CoachText("You have worked through ${state.lesson.title.lowercase()}. Look for it in your next game.")
    }
}

@Composable
private fun FinishedButtons(viewModel: LessonViewModel, actions: LessonActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        val main = Modifier.weight(1f)
        val onNext = actions.onNextLesson
        if (onNext != null) PrimaryButton("Next lesson", onNext, main) else PrimaryButton("Done", actions.onBack, main)
        SecondaryButton("Repeat", viewModel::restart)
    }
}
