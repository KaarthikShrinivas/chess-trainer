package com.chesstrainer.app.feature.lesson

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.chesstrainer.app.feature.game.MoveInputOutcome
import com.chesstrainer.app.feature.game.MoveInputReducer
import com.chesstrainer.app.feature.game.MoveInputState
import com.chesstrainer.app.feature.learn.LessonProgressStore
import com.chesstrainer.app.util.runCatchingCancellable
import com.chesstrainer.app.util.userMessage
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.SearchLimit
import com.chesstrainer.engine.SearchResult
import com.chesstrainer.lessons.FindMoveProgress
import com.chesstrainer.lessons.Lesson
import com.chesstrainer.lessons.LessonStep
import com.chesstrainer.lessons.PlayOutJudge
import com.chesstrainer.lessons.PlayOutVerdict
import com.chesstrainer.lessons.fromOtherSide
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Runs one lesson step by step: explanations, find-the-move puzzles with scripted replies,
 * and play-outs against the engine judged by [PlayOutJudge].
 */
class LessonViewModel(
    lesson: Lesson,
    private val engine: ChessEngine,
    private val progressStore: LessonProgressStore,
    private val engineDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _state = MutableStateFlow(LessonUiState(lesson, 0, stepStateFor(lesson.steps.first())))
    val state: StateFlow<LessonUiState> = _state.asStateFlow()

    /** The pending reply or engine search; cancelled when the step changes. */
    private var job: Job? = null

    init {
        onStepStarted()
    }

    // ---- Navigation between steps ----------------------------------------------------------------

    /** Moves to the next step, or finishes the lesson after the last one. */
    fun next() {
        val current = _state.value
        if (current.isLastStep) {
            progressStore.markCompleted(current.lesson.id)
            _state.update { it.copy(isFinished = true) }
            return
        }
        showStep(current.stepIndex + 1)
    }

    /** Starts the current step again from its first position. */
    fun retry() = showStep(_state.value.stepIndex)

    /** Back to the first step, after finishing. */
    fun restart() = showStep(0)

    private fun showStep(index: Int) {
        cancelJob()
        _state.update {
            LessonUiState(lesson = it.lesson, stepIndex = index, stepState = stepStateFor(it.lesson.steps[index]))
        }
        onStepStarted()
    }

    private fun onStepStarted() {
        if (_state.value.step is LessonStep.PlayOut) {
            job = viewModelScope.launch { runEngine { engine.newGame() } }
        }
    }

    // ---- Board input -----------------------------------------------------------------------------

    fun onSquareTap(square: Square) {
        val current = _state.value
        if (!current.canMove) return
        applyInput(MoveInputReducer.onTap(current.game.position, current.input, square))
    }

    fun onPromotionChosen(type: PieceType) {
        val current = _state.value
        applyInput(MoveInputReducer.onPromotionChosen(current.game.position, current.input, type))
    }

    fun onPromotionCancelled() {
        _state.update { it.copy(input = MoveInputState.Idle) }
    }

    private fun applyInput(outcome: MoveInputOutcome) {
        when (outcome) {
            is MoveInputOutcome.Updated -> _state.update { it.copy(input = outcome.state) }
            is MoveInputOutcome.Play -> onUserMove(outcome.move)
        }
    }

    private fun onUserMove(move: Move) {
        _state.update { it.copy(input = MoveInputState.Idle, hintShown = false, hintMove = null) }
        when (val stepState = _state.value.stepState) {
            is StepState.Solving -> solve(stepState, move)
            is StepState.Playing -> playOut(stepState, move)
            is StepState.Reading -> Unit
        }
    }

    // ---- Hints -----------------------------------------------------------------------------------

    /** Shows the step's hint; in play-outs the engine also suggests a move. */
    fun showHint() {
        val current = _state.value
        if (!current.canMove) return
        _state.update { it.copy(hintShown = true) }
        if (current.stepState !is StepState.Playing) return
        val position = current.game.position
        job = viewModelScope.launch {
            val best = runEngine { engine.search(position, SearchLimit(moveTimeMs = HINT_SEARCH_MS)) }?.bestMove
            _state.update { if (it.game.position == position) it.copy(hintMove = best) else it }
        }
    }

    // ---- Find the move ---------------------------------------------------------------------------

    private fun solve(stepState: StepState.Solving, move: Move) {
        val next = stepState.progress.submit(move)
        if (next == null) {
            _state.update { it.copy(stepState = stepState.copy(lastWrong = true)) }
            return
        }
        _state.update { it.copy(stepState = StepState.Solving(next)) }
        if (!next.replyDue) return
        job = viewModelScope.launch {
            delay(REPLY_PAUSE_MS)
            _state.update { state ->
                val solving = state.stepState as? StepState.Solving
                if (solving?.progress === next) state.copy(stepState = StepState.Solving(next.playReply())) else state
            }
        }
    }

    // ---- Play out against the engine -------------------------------------------------------------

    private fun playOut(stepState: StepState.Playing, move: Move) {
        val step = _state.value.step as LessonStep.PlayOut
        val userColor = step.orientation
        val afterUser = stepState.game.play(move)
        _state.update { it.copy(stepState = StepState.Playing(afterUser)) }
        if (afterUser.isOver) {
            setVerdict(afterUser, PlayOutJudge.afterUserMove(step.goal, afterUser, userColor, null))
            return
        }
        _state.update { it.copy(isOpponentThinking = true) }
        job = viewModelScope.launch {
            val search = runEngine { engine.search(afterUser.position, SearchLimit(moveTimeMs = OPPONENT_SEARCH_MS)) }
            _state.update { it.copy(isOpponentThinking = false) }
            if (search == null) return@launch
            val verdict = PlayOutJudge.afterUserMove(step.goal, afterUser, userColor, userScore(search))
            setVerdict(afterUser, verdict)
            val reply = search.bestMove
            if (verdict != PlayOutVerdict.Ongoing || reply == null) return@launch
            val afterReply = afterUser.play(reply)
            setVerdict(afterReply, PlayOutJudge.afterOpponentMove(step.goal, afterReply, userColor))
        }
    }

    private fun setVerdict(game: Game, verdict: PlayOutVerdict) {
        _state.update { it.copy(stepState = StepState.Playing(game, verdict)) }
    }

    /** The engine searched with the opponent to move; the judge wants the user's view. */
    private fun userScore(search: SearchResult) = search.lines.firstOrNull()?.score?.fromOtherSide()

    // ---- Engine plumbing -------------------------------------------------------------------------

    private fun cancelJob() {
        job?.cancel()
        job = null
    }

    /** Runs an engine call off the main thread; a failure becomes a visible error instead of a crash. */
    private suspend fun <T> runEngine(block: suspend () -> T): T? =
        runCatchingCancellable { withContext(engineDispatcher) { block() } }
            .onFailure { e ->
                _state.update {
                    it.copy(
                        engineError = "Engine error: ${e.userMessage}",
                        isOpponentThinking = false,
                    )
                }
            }
            .getOrNull()

    companion object {
        /** Pause before a scripted reply, so the user sees their own move land first. */
        internal const val REPLY_PAUSE_MS = 500L

        /** Opponent search time in play-outs: strong enough to defend well, quick enough to feel live. */
        private const val OPPONENT_SEARCH_MS = 400L
        private const val HINT_SEARCH_MS = 400L

        private fun stepStateFor(step: LessonStep): StepState {
            val game = Game.new(step.start)
            return when (step) {
                is LessonStep.Explain -> StepState.Reading(game)
                is LessonStep.FindMove -> StepState.Solving(FindMoveProgress(step))
                is LessonStep.PlayOut -> StepState.Playing(game)
            }
        }

        fun factory(
            lesson: Lesson,
            engine: ChessEngine,
            progressStore: LessonProgressStore,
        ): ViewModelProvider.Factory =
            viewModelFactory { initializer { LessonViewModel(lesson, engine, progressStore) } }
    }
}
