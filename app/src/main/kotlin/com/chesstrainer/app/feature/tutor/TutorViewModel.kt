package com.chesstrainer.app.feature.tutor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.chesstrainer.app.data.ReviewJob
import com.chesstrainer.app.data.ReviewQueue
import com.chesstrainer.app.data.SavedReviews
import com.chesstrainer.app.feature.game.MoveInputOutcome
import com.chesstrainer.app.feature.game.MoveInputReducer
import com.chesstrainer.app.feature.game.MoveInputState
import com.chesstrainer.app.util.runCatchingCancellable
import com.chesstrainer.app.util.userMessage
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.notation.San
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.review.GameReview
import com.chesstrainer.tutor.CoachScript
import com.chesstrainer.tutor.TutorAnalyzer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Post-game tutor: makes sure the game is reviewed, studies its key moments, then walks the
 * player through each one: find the better move, see why, learn the pattern.
 */
class TutorViewModel(
    private val gameId: String,
    private val store: GameStore,
    private val reviews: SavedReviews,
    private val queue: ReviewQueue,
    private val tutorAnalyzer: TutorAnalyzer,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _state = MutableStateFlow<TutorUiState>(TutorUiState.Loading)
    val state: StateFlow<TutorUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    fun retry() = load()

    // ---- Loading ---------------------------------------------------------------------------------

    private fun load() {
        loadJob?.cancel()
        _state.value = TutorUiState.Loading
        loadJob = viewModelScope.launch {
            _state.value = runCatchingCancellable { buildSession() }.getOrElse { TutorUiState.Failed(it.userMessage) }
        }
    }

    private suspend fun buildSession(): TutorUiState {
        val stored = withContext(io) { store.load(gameId) } ?: return TutorUiState.Failed(
            "This game is no longer saved.",
        )
        val game = withContext(io) { reviews.gameOf(stored) } ?: return TutorUiState.Failed(
            "This game could not be read.",
        )
        val review = withContext(io) { reviews.savedReview(gameId, game) } ?: reviewNow(game)
        // Games without a known side (some imports) are taught from White's side.
        val userColor = stored.info.userColor ?: Color.WHITE
        _state.value = TutorUiState.Studying(0, 1)
        val moments = withContext(io) {
            tutorAnalyzer.analyse(game, review, userColor) { done, total ->
                _state.value = TutorUiState.Studying(
                    done,
                    total,
                )
            }
        }
        if (moments.isEmpty()) return TutorUiState.CleanGame
        return TutorUiState.Session(
            lessons = moments.map { MomentLesson(it, CoachScript.notesFor(it)) },
            orientation = userColor,
            summary = CoachScript.summary(moments),
        )
    }

    /** Hands the game to the background review queue and follows it; the review outlives this screen. */
    private suspend fun reviewNow(game: Game): GameReview {
        queue.request(gameId)
        val finished = queue.jobs
            .map { it[gameId] }
            .onEach { job ->
                _state.value = when (job) {
                    is ReviewJob.Running -> TutorUiState.Reviewing(job.done, job.total)
                    else -> TutorUiState.Reviewing(0, game.ply + 1)
                }
            }
            .first { it is ReviewJob.Done || it is ReviewJob.Failed }
        if (finished is ReviewJob.Failed) error(finished.message)
        return withContext(io) { reviews.savedReview(gameId, game) } ?: error("The review could not be saved.")
    }

    // ---- Quiz: find the better move ----------------------------------------------------------------

    fun onSquareTap(square: Square) {
        val session = session() ?: return
        if (!session.canMove) return
        applyInput(MoveInputReducer.onTap(session.boardPosition, session.input, square))
    }

    fun onPromotionChosen(type: PieceType) {
        val session = session() ?: return
        applyInput(MoveInputReducer.onPromotionChosen(session.boardPosition, session.input, type))
    }

    fun onPromotionCancelled() = updateSession { it.copy(input = MoveInputState.Idle) }

    private fun applyInput(outcome: MoveInputOutcome) {
        when (outcome) {
            is MoveInputOutcome.Updated -> updateSession { it.copy(input = outcome.state) }
            is MoveInputOutcome.Play -> onGuess(outcome.move)
        }
    }

    private fun onGuess(move: Move) = updateSession { session ->
        val quiz = session.phase as? MomentPhase.Quiz ?: return@updateSession session
        val moment = session.current.moment
        val next = when {
            move == moment.bestMove -> MomentPhase.Explained(solved = true)
            quiz.wrongTries + 1 >= MAX_TRIES -> MomentPhase.Explained(solved = false)
            else -> quiz.copy(wrongTries = quiz.wrongTries + 1, lastWrong = San.write(moment.before, move))
        }
        session.copy(phase = next, input = MoveInputState.Idle)
    }

    fun showHint() = updateSession { session ->
        val quiz = session.phase as? MomentPhase.Quiz ?: return@updateSession session
        session.copy(phase = quiz.copy(hintShown = true))
    }

    /** Gives up on the quiz and shows the answer. */
    fun reveal() = updateSession { session ->
        if (session.phase is MomentPhase.Quiz) {
            session.copy(
                phase = MomentPhase.Explained(solved = false),
                input = MoveInputState.Idle,
            )
        } else {
            session
        }
    }

    // ---- Explanation: step through the best line -----------------------------------------------------

    fun stepLine(delta: Int) = updateSession { session ->
        val explained = session.phase as? MomentPhase.Explained ?: return@updateSession session
        val step = (explained.lineStep + delta).coerceIn(0, session.current.lineLength)
        session.copy(phase = explained.copy(lineStep = step))
    }

    // ---- Between moments -----------------------------------------------------------------------------

    /** Next moment, or the summary after the last one. */
    fun next() = updateSession { session ->
        if (session.isLastMoment) {
            session.copy(isFinished = true)
        } else {
            session.copy(index = session.index + 1, phase = MomentPhase.Quiz(), input = MoveInputState.Idle)
        }
    }

    /** Starts the session again from the first moment. */
    fun restart() = updateSession {
        it.copy(index = 0, phase = MomentPhase.Quiz(), input = MoveInputState.Idle, isFinished = false)
    }

    private fun session(): TutorUiState.Session? = _state.value as? TutorUiState.Session

    private fun updateSession(change: (TutorUiState.Session) -> TutorUiState.Session) {
        _state.update { if (it is TutorUiState.Session) change(it) else it }
    }

    companion object {
        /** Wrong guesses before the answer is shown. */
        internal const val MAX_TRIES = 2

        fun factory(
            gameId: String,
            store: GameStore,
            reviews: SavedReviews,
            queue: ReviewQueue,
            tutorAnalyzer: TutorAnalyzer,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { TutorViewModel(gameId, store, reviews, queue, tutorAnalyzer) }
        }
    }
}
