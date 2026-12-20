package com.chesstrainer.app.feature.tutor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.chesstrainer.app.data.SavedReviews
import com.chesstrainer.app.data.TutorJob
import com.chesstrainer.app.data.TutorQueue
import com.chesstrainer.app.data.UserSide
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
import com.chesstrainer.tutor.CoachScript
import com.chesstrainer.tutor.GameAdvice
import com.chesstrainer.tutor.TutorBuilder
import com.chesstrainer.tutor.TutorSession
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
 * Post-game tutor: works out the player's side, has the game prepared in the background
 * (review, then an in-depth study of the key moments), then walks the player through each moment:
 * find the better move, see why, learn the pattern or plan. Preparation outlives this screen.
 *
 * @param username the player's saved chess.com username, used to find their side in imported games.
 */
class TutorViewModel(
    private val gameId: String,
    private val store: GameStore,
    private val reviews: SavedReviews,
    private val queue: TutorQueue,
    private val username: () -> String,
    private val voice: CoachVoice = CoachVoice.None,
    private val mode: TutorModeSetting = TutorModeSetting.QUICK,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _state = MutableStateFlow<TutorUiState>(TutorUiState.Loading)
    val state: StateFlow<TutorUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var aiJob: Job? = null

    init {
        load(::openSaved)
    }

    fun retry() = load(::openSaved)

    /** The player says which side they had, for games where it is not known. */
    fun chooseSide(color: Color) {
        if (_state.value !is TutorUiState.ChooseSide) return
        load { game -> prepare(game, color) }
    }

    // ---- Loading ---------------------------------------------------------------------------------

    private fun load(step: suspend (Game) -> TutorUiState) {
        loadJob?.cancel()
        _state.value = TutorUiState.Loading
        loadJob = viewModelScope.launch {
            _state.value = runCatchingCancellable {
                val game = loadGame() ?: return@runCatchingCancellable TutorUiState.Failed(
                    "This game could not be opened.",
                )
                step(game)
            }.getOrElse { TutorUiState.Failed(it.userMessage) }
            askAiCoach()
        }
    }

    private suspend fun loadGame(): Game? = withContext(io) { store.load(gameId)?.let(reviews::gameOf) }

    /** A saved session for the player's side opens at once; otherwise the side is found and preparation starts. */
    private suspend fun openSaved(game: Game): TutorUiState {
        val info = withContext(io) { store.load(gameId)?.info } ?: return TutorUiState.Failed(
            "This game is no longer saved.",
        )
        val side = UserSide.of(info, username())
        val saved = withContext(io) { queue.saved(gameId) }
        if (saved != null && (side == null || saved.userColor == side)) {
            sessionFrom(game, saved)?.let { return it }
        }
        if (side == null) return TutorUiState.ChooseSide(white = info.white, black = info.black)
        return prepare(game, side)
    }

    /** Hands the game to the background tutor queue and follows it. */
    private suspend fun prepare(game: Game, side: Color): TutorUiState {
        queue.request(gameId, side)
        val finished = queue.jobs
            .map { it[gameId] }
            .onEach { job -> _state.value = progressState(job, game) }
            .first { it is TutorJob.Done || it is TutorJob.Failed }
        if (finished is TutorJob.Failed) return TutorUiState.Failed(finished.message)
        val saved = withContext(io) { queue.saved(gameId) } ?: return TutorUiState.Failed(
            "The tutor session could not be saved.",
        )
        return sessionFrom(game, saved) ?: TutorUiState.Failed("The review of this game could not be read.")
    }

    private fun progressState(job: TutorJob?, game: Game): TutorUiState = when (job) {
        is TutorJob.Reviewing -> TutorUiState.Reviewing(job.done, job.total)
        is TutorJob.Studying -> TutorUiState.Studying(job.done, job.total)
        TutorJob.Waiting, null -> TutorUiState.Queued
        TutorJob.Done, is TutorJob.Failed -> TutorUiState.Reviewing(game.ply + 1, game.ply + 1)
    }

    /** Rebuilds the coaching from saved engine lines; null when the game's review is missing. */
    private suspend fun sessionFrom(game: Game, saved: TutorSession): TutorUiState? = withContext(io) {
        val review = reviews.savedReview(gameId, game) ?: return@withContext null
        val moments = TutorBuilder.build(game, review, saved.moments)
        if (moments.isEmpty()) return@withContext TutorUiState.CleanGame
        TutorUiState.Session(
            lessons = moments.map(::lessonOf),
            orientation = saved.userColor,
            summary = CoachScript.summary(moments),
            advice = GameAdvice.build(game, review, saved.userColor, moments),
            inDepth = mode.isInDepth(),
            aiReady = voice.isAvailable,
        )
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
    fun next() {
        updateSession { session ->
            if (session.isLastMoment) {
                session.copy(isFinished = true)
            } else {
                session.copy(index = session.index + 1, phase = MomentPhase.Quiz(), input = MoveInputState.Idle)
            }
        }
        askAiCoach()
    }

    /** Starts the session again from the first moment. */
    fun restart() {
        updateSession {
            it.copy(index = 0, phase = MomentPhase.Quiz(), input = MoveInputState.Idle, isFinished = false)
        }
        askAiCoach()
    }

    // ---- AI coach ------------------------------------------------------------------------------------

    /**
     * Starts the AI coach on the current moment while the player is still thinking, so the explanation
     * is usually ready when the answer is shown. Moments it cannot explain keep the template.
     */
    private fun askAiCoach() {
        val session = session()?.takeUnless { it.isFinished || !it.inDepth } ?: return
        val index = session.index
        if (!voice.isAvailable || session.aiNotes.containsKey(index)) return
        aiJob?.cancel()
        setAiNote(index, AiNote.Writing)
        aiJob = viewModelScope.launch {
            var text: String? = null
            try {
                text = voice.explain(session.current.brief)
            } finally {
                setAiNote(index, text?.let(AiNote::Ready))
            }
        }
    }

    /** Switches between the quick lesson and the in-depth lesson with the AI coach. */
    fun setInDepth(inDepth: Boolean) {
        mode.setInDepth(inDepth)
        updateSession { it.copy(inDepth = inDepth, aiReady = voice.isAvailable) }
        if (inDepth) {
            askAiCoach()
        } else {
            aiJob?.cancel()
            voice.releaseSoon()
        }
    }

    /** Back from the AI coach settings: a model may have been set up meanwhile. */
    fun refreshAiCoach() {
        updateSession { it.copy(aiReady = voice.isAvailable) }
        askAiCoach()
    }

    override fun onCleared() {
        voice.releaseSoon()
    }

    private fun setAiNote(index: Int, note: AiNote?) = updateSession {
        it.copy(aiNotes = if (note == null) it.aiNotes - index else it.aiNotes + (index to note))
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
            queue: TutorQueue,
            username: () -> String,
            voice: CoachVoice,
            mode: TutorModeSetting,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { TutorViewModel(gameId, store, reviews, queue, username, voice, mode) }
        }
    }
}
