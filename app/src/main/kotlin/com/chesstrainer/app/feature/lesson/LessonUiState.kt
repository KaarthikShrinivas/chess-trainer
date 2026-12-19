package com.chesstrainer.app.feature.lesson

import com.chesstrainer.app.feature.game.MoveInputState
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Move
import com.chesstrainer.lessons.FindMoveProgress
import com.chesstrainer.lessons.Lesson
import com.chesstrainer.lessons.LessonStep
import com.chesstrainer.lessons.PlayOutVerdict

/** What the current step is doing; each kind of step keeps its own state. */
sealed interface StepState {
    val game: Game

    /** Explain steps: nothing to do but read. */
    data class Reading(override val game: Game) : StepState

    /** Find-move steps. [lastWrong] is set after a wrong move until the next attempt. */
    data class Solving(val progress: FindMoveProgress, val lastWrong: Boolean = false) : StepState {
        override val game: Game get() = progress.game
    }

    /** Play-out steps against the engine. */
    data class Playing(override val game: Game, val verdict: PlayOutVerdict = PlayOutVerdict.Ongoing) : StepState
}

/** Lesson screen state. */
data class LessonUiState(
    val lesson: Lesson,
    val stepIndex: Int,
    val stepState: StepState,
    val input: MoveInputState = MoveInputState.Idle,
    val hintShown: Boolean = false,
    /** Engine suggestion shown with the hint in play-out steps. */
    val hintMove: Move? = null,
    val isOpponentThinking: Boolean = false,
    val engineError: String? = null,
    val isFinished: Boolean = false,
) {
    val step: LessonStep get() = lesson.steps[stepIndex]
    val isLastStep: Boolean get() = stepIndex == lesson.steps.lastIndex
    val game: Game get() = stepState.game

    /** True once the step's task is done, so "Next" is the main action. */
    val isStepDone: Boolean
        get() = when (val s = stepState) {
            is StepState.Reading -> true
            is StepState.Solving -> s.progress.isComplete
            is StepState.Playing -> s.verdict is PlayOutVerdict.Passed
        }

    val isStepFailed: Boolean get() = (stepState as? StepState.Playing)?.verdict is PlayOutVerdict.Failed

    /** The board accepts a move only while the step waits for the user. */
    val canMove: Boolean
        get() = when (val s = stepState) {
            is StepState.Reading -> false

            is StepState.Solving -> !s.progress.isComplete && !s.progress.replyDue

            is StepState.Playing ->
                s.verdict == PlayOutVerdict.Ongoing && !isOpponentThinking &&
                    engineError == null && s.game.position.sideToMove == step.orientation
        }

    /** The arrow on the board: the lesson's own arrows, or the hinted move. */
    val arrows: List<Move>
        get() {
            val explain = step as? LessonStep.Explain
            if (explain != null) return explain.arrows
            if (!hintShown || !canMove) return emptyList()
            val hinted = (stepState as? StepState.Solving)?.progress?.expectedMove ?: hintMove
            return listOfNotNull(hinted)
        }

    /** The line under the instructions: feedback on the last action, or the hint. */
    val feedback: Feedback?
        get() {
            engineError?.let { return Feedback(it, FeedbackTone.BAD) }
            return when (val s = stepState) {
                is StepState.Reading -> null

                is StepState.Solving -> when {
                    s.progress.isComplete -> Feedback((step as LessonStep.FindMove).success, FeedbackTone.GOOD)
                    s.lastWrong -> Feedback("Not this one. Try again.", FeedbackTone.BAD)
                    hintShown -> Feedback(hintText, FeedbackTone.NEUTRAL)
                    else -> null
                }

                is StepState.Playing -> when (val v = s.verdict) {
                    is PlayOutVerdict.Passed -> Feedback(v.message, FeedbackTone.GOOD)
                    is PlayOutVerdict.Failed -> Feedback(v.message, FeedbackTone.BAD)
                    PlayOutVerdict.Ongoing -> if (hintShown) Feedback(hintText, FeedbackTone.NEUTRAL) else null
                }
            }
        }

    private val hintText: String
        get() = when (val s = step) {
            is LessonStep.FindMove -> s.hint
            is LessonStep.PlayOut -> s.hint
            is LessonStep.Explain -> ""
        }
}

enum class FeedbackTone { GOOD, BAD, NEUTRAL }

data class Feedback(val text: String, val tone: FeedbackTone)
