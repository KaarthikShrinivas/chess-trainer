package com.chesstrainer.app.feature.tutor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chesstrainer.app.feature.game.MoveSoundEffect
import com.chesstrainer.app.feature.game.PromotionDialog
import com.chesstrainer.app.settings.LocalBoardTheme
import com.chesstrainer.app.ui.components.BoardPanelLayout
import com.chesstrainer.app.ui.components.CenteredColumn
import com.chesstrainer.app.ui.components.CoachText
import com.chesstrainer.app.ui.components.MessageScreen
import com.chesstrainer.app.ui.components.MutedText
import com.chesstrainer.app.ui.components.PrimaryButton
import com.chesstrainer.app.ui.components.ScreenTopBar
import com.chesstrainer.app.ui.components.SecondaryButton
import com.chesstrainer.app.ui.components.StepSquares
import com.chesstrainer.app.ui.components.WaitingScreen
import com.chesstrainer.app.ui.components.fullScreen
import com.chesstrainer.app.ui.theme.ChessColors
import com.chesstrainer.app.ui.theme.CoachType
import com.chesstrainer.app.ui.theme.Spacing
import com.chesstrainer.core.model.Move
import com.chesstrainer.ui.board.BoardArrow
import com.chesstrainer.ui.board.ChessBoard
import com.chesstrainer.core.model.Color as ChessColor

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

/** The post-game coach: the board with a moment of the game, and what the coach says about it. */
@Composable
fun TutorScreen(viewModel: TutorViewModel, actions: TutorActions) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fullScreen()) {
        TutorTopBar(state as? TutorUiState.Session, actions.onBack)
        when (val current = state) {
            TutorUiState.Loading -> WaitingScreen("Opening the game.", progress = null)

            is TutorUiState.ChooseSide -> SideChooser(current, viewModel::chooseSide)

            TutorUiState.Queued -> WaitingForCoach("Another game is being looked at first.", null, actions.onBack)

            is TutorUiState.Reviewing -> WaitingForCoach(
                "Going through the game, move ${current.done} of ${current.total}.",
                current.done.toFloat() / current.total.coerceAtLeast(1),
                actions.onBack,
            )

            is TutorUiState.Studying -> WaitingForCoach(
                "Studying moment ${(current.done + 1).coerceAtMost(current.total)} of ${current.total} in depth.",
                current.done.toFloat() / current.total.coerceAtLeast(1),
                actions.onBack,
            )

            is TutorUiState.Failed -> MessageScreen(current.message, "Try again", viewModel::retry)

            TutorUiState.CleanGame -> MessageScreen(
                "No big mistakes in this game. Well played. Keep it up in the next one.",
                "Back",
                actions.onBack,
            )

            is TutorUiState.Session -> SessionContent(current, viewModel, actions)
        }
    }
}

/** "Move 7" with one square per moment; just "Coach" outside the moments. */
@Composable
private fun TutorTopBar(session: TutorUiState.Session?, onBack: () -> Unit) {
    val open = session?.takeIf { !it.isFinished }
    ScreenTopBar(open?.let { "Move ${it.current.moment.before.fullmoveNumber}" } ?: "Coach", onBack) {
        open?.let { StepSquares(it.index, it.lessons.size) }
    }
}

@Composable
private fun WaitingForCoach(text: String, progress: Float?, onLeave: () -> Unit) {
    WaitingScreen(
        text,
        progress,
        note = "This keeps running if you leave. Come back any time from Your games.",
        onLeave = onLeave,
    )
}

/** Asks which side the player had, for imported games where it is not known. */
@Composable
private fun SideChooser(state: TutorUiState.ChooseSide, onChoose: (ChessColor) -> Unit) {
    CenteredColumn {
        CoachText("Which side were you?", style = CoachType.headline)
        MutedText("Save your chess.com username in Import and this is picked for you.")
        PrimaryButton("White, ${state.white}", { onChoose(ChessColor.WHITE) }, Modifier.fillMaxWidth())
        SecondaryButton("Black, ${state.black}", { onChoose(ChessColor.BLACK) }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun SessionContent(state: TutorUiState.Session, viewModel: TutorViewModel, actions: TutorActions) {
    // A new moment, or its answer, starts at the top again.
    val scroll = key(state.index, state.phase is MomentPhase.Explained, state.isFinished) { rememberScrollState() }
    BoardPanelLayout(
        board = { size -> TutorBoard(state, viewModel, size) },
        scroll = scroll,
        panel = {
            val phase = state.phase
            when {
                state.isFinished -> SummaryPanel(state, actions)
                phase is MomentPhase.Quiz -> QuizPanel(state.current, phase)
                phase is MomentPhase.Explained -> ExplainedPanel(state, phase, viewModel, actions)
            }
        },
        actions = { SessionButtons(state, viewModel, actions.onBack) },
    )
    if (state.input.pendingPromotion != null) {
        PromotionDialog(state.boardPosition.sideToMove, viewModel::onPromotionChosen, viewModel::onPromotionCancelled)
    }
}

@Composable
private fun TutorBoard(state: TutorUiState.Session, viewModel: TutorViewModel, boardSize: Dp) {
    val lineStep = (state.phase as? MomentPhase.Explained)?.lineStep ?: 0
    MoveSoundEffect(state.boardPosition, state.boardLastMove, lineStep, isGameOver = false)
    ChessBoard(
        position = state.boardPosition,
        onSquareTap = viewModel::onSquareTap,
        modifier = Modifier.size(boardSize),
        theme = LocalBoardTheme.current,
        orientation = state.orientation,
        selected = state.input.selected,
        legalTargets = state.input.legalTargets,
        lastMove = state.boardLastMove,
        arrows = boardArrows(state),
    )
}

/** At the start of the explanation: your move in red, the best move in gold. Then the next move of the line. */
private fun boardArrows(state: TutorUiState.Session): List<BoardArrow> {
    val explained = state.phase as? MomentPhase.Explained ?: return emptyList()
    if (state.isFinished) return emptyList()
    val moment = state.current.moment
    if (explained.lineStep == 0) {
        return listOf(arrow(moment.review.move, ChessColors.Bad), arrow(moment.bestMove, ChessColors.Good))
    }
    val nextMove = moment.best.moves.getOrNull(explained.lineStep) ?: return emptyList()
    return listOf(arrow(nextMove, ChessColors.Good))
}

private fun arrow(move: Move, color: Color) = BoardArrow(move.from, move.to, color.copy(alpha = ARROW_ALPHA))

/** The answer and its explanation, then how to spot it, then the pattern or the theory behind it. */
@Composable
private fun ExplainedPanel(
    state: TutorUiState.Session,
    phase: MomentPhase.Explained,
    viewModel: TutorViewModel,
    actions: TutorActions,
) {
    Explanation(state.current, phase)
    LinePlayer(state.current, phase, onStep = viewModel::stepLine)
    SpotSection(state.current.spot)
    LessonModeSwitch(state.inDepth, viewModel::setInDepth)
    if (state.inDepth) {
        TheorySections(state.current, onTrain = { actions.onTrain(state.index) })
    } else {
        PatternSection(state.current.notes, actions)
    }
}

/** What can be done now; always at the bottom of the screen. */
@Composable
private fun SessionButtons(state: TutorUiState.Session, viewModel: TutorViewModel, onDone: () -> Unit) {
    val phase = state.phase
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        val main = Modifier.weight(1f)
        when {
            state.isFinished -> {
                PrimaryButton("Done", onDone, main)
                SecondaryButton("Start again", viewModel::restart)
            }

            phase is MomentPhase.Quiz -> {
                PrimaryButton("Show me", viewModel::reveal, main)
                SecondaryButton("Hint", viewModel::showHint, enabled = !phase.hintShown)
            }

            else -> PrimaryButton(if (state.isLastMoment) "See summary" else "Next moment", viewModel::next, main)
        }
    }
}
