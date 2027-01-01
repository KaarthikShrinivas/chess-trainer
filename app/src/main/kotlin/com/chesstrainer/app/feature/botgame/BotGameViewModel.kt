package com.chesstrainer.app.feature.botgame

import androidx.compose.ui.unit.coerceAtLeast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.chesstrainer.app.data.BackgroundGate
import com.chesstrainer.app.feature.game.HistoryStep
import com.chesstrainer.app.feature.game.HistoryView
import com.chesstrainer.app.feature.game.MoveInputOutcome
import com.chesstrainer.app.feature.game.MoveInputReducer
import com.chesstrainer.app.feature.game.MoveInputState
import com.chesstrainer.app.feature.game.formatClock
import com.chesstrainer.app.feature.games.FinishedGameSaver
import com.chesstrainer.app.util.runCatchingCancellable
import com.chesstrainer.app.util.userMessage
import com.chesstrainer.bots.BotPlayer
import com.chesstrainer.bots.BotProfile
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.label
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.gamestore.GameInfo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A game against a bot. The bot replies automatically after each user move.
 *
 * @param timeControl null for an untimed game.
 * @param saver stores each finished game so it can be reviewed later.
 * @param timeSource monotonic milliseconds; injectable so tests can control the clock.
 */
class BotGameViewModel(
    bot: BotProfile,
    userColor: Color,
    timeControl: TimeControl?,
    private val botPlayer: BotPlayer,
    private val saver: FinishedGameSaver = FinishedGameSaver.NONE,
    private val engineDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val timeSource: () -> Long = ::monotonicMillis,
    private val backgroundGate: BackgroundGate? = null,
) : ViewModel() {

    /** Held while a game is in progress: background reviews wait, so the bot always has the engine. */
    private var engineLease: AutoCloseable? = null

    private val _state = MutableStateFlow(BotGameUiState(bot = bot, userColor = userColor, timeControl = timeControl))
    val state: StateFlow<BotGameUiState> = _state.asStateFlow()

    private var botJob: Job? = null
    private var tickerJob: Job? = null

    /** The finished game already handed to [saver], so each game is saved once. */
    private var lastSavedGame: Game? = null

    init {
        startNewGame()
    }

    // ---- User input ----------------------------------------------------------------------------

    /** While an earlier move is on screen, a tap only returns to the live position. */
    fun onSquareTap(square: Square) {
        val current = _state.value
        if (current.isViewingHistory) {
            showHistory(HistoryView.LIVE)
            return
        }
        if (!current.isUsersTurn || current.isBotThinking) return
        applyInput(MoveInputReducer.onTap(current.game.position, current.input, square))
    }

    fun onPromotionChosen(type: PieceType) {
        val current = _state.value
        applyInput(MoveInputReducer.onPromotionChosen(current.game.position, current.input, type))
    }

    fun onPromotionCancelled() {
        _state.update { it.copy(input = MoveInputState.Idle) }
    }

    // ---- History -------------------------------------------------------------------------------

    fun onHistoryStep(step: HistoryStep) {
        val current = _state.value
        showHistory(current.history.step(step, current.game.ply))
    }

    fun onGoToPly(ply: Int) {
        val current = _state.value
        showHistory(current.history.goTo(ply, current.game.ply))
    }

    private fun showHistory(view: HistoryView) {
        _state.update { it.copy(history = view, input = MoveInputState.Idle) }
    }

    // ---- Game actions --------------------------------------------------------------------------

    /** Takes back the user's last move and any bot reply after it (untimed games only). */
    fun undo() {
        if (!_state.value.canUndo) return
        cancelBotMove()
        _state.update {
            it.copy(
                game = undoToUsersTurn(it.game, it.userColor),
                input = MoveInputState.Idle,
                history = HistoryView.LIVE,
                savedGameId = null,
            )
        }
        requestBotMoveIfDue()
    }

    fun resign() {
        if (_state.value.game.isOver) return
        cancelBotMove()
        endGame { it.resign(_state.value.userColor) }
    }

    fun rematch() = startNewGame()

    fun retryEngine() {
        _state.update { it.copy(engineError = null) }
        requestBotMoveIfDue()
    }

    // ---- Game flow -----------------------------------------------------------------------------

    private fun startNewGame() {
        cancelBotMove()
        stopTicker()
        releaseEngineLease()
        engineLease = backgroundGate?.hold()
        _state.update { BotGameUiState(bot = it.bot, userColor = it.userColor, timeControl = it.timeControl) }
        viewModelScope.launch {
            runEngine { botPlayer.newGame() }
            requestBotMoveIfDue()
        }
    }

    private fun applyInput(outcome: MoveInputOutcome) {
        when (outcome) {
            is MoveInputOutcome.Updated -> _state.update { it.copy(input = outcome.state) }

            is MoveInputOutcome.Play -> {
                playMove(outcome.move)
                requestBotMoveIfDue()
            }
        }
    }

    /** Plays [move], presses the clock, and stops the clock if the move ended the game. */
    private fun playMove(move: Move) {
        val now = timeSource()
        _state.update {
            val game = it.game.play(move)
            val clock = it.clock?.afterMove(mover = it.game.position.sideToMove, now = now)
            it.copy(
                game = game,
                clock = if (game.isOver) clock?.stop(now) else clock,
                now = now,
                input = MoveInputState.Idle,
            )
        }
        if (_state.value.game.isOver) {
            stopTicker()
            saveIfFinished()
        } else {
            ensureTicker()
        }
    }

    /** Ends the game through [end] (resign, timeout) and freezes the clock. */
    private fun endGame(end: (Game) -> Game) {
        val now = timeSource()
        stopTicker()
        _state.update {
            it.copy(
                game = end(it.game),
                clock = it.clock?.stop(now),
                now = now,
                input = MoveInputState.Idle,
            )
        }
        saveIfFinished()
    }

    /** Saves a finished game once, then records its id so the screen can offer a review. */
    private fun saveIfFinished() {
        val current = _state.value
        val game = current.game
        if (!game.isOver || lastSavedGame === game) return
        lastSavedGame = game
        releaseEngineLease()
        viewModelScope.launch {
            val id = saver.save(game, gameInfo(current), game.status.label)
            _state.update { if (it.game === game) it.copy(savedGameId = id) else it }
        }
    }

    private fun gameInfo(state: BotGameUiState): GameInfo {
        val you = "You"
        val (white, black) = if (state.userColor == Color.WHITE) you to state.bot.name else state.bot.name to you
        return GameInfo(white = white, black = black, userColor = state.userColor, timeControl = state.timeControl?.id)
    }

    private fun releaseEngineLease() {
        engineLease?.close()
        engineLease = null
    }

    override fun onCleared() {
        releaseEngineLease()
    }

    // ---- Bot -----------------------------------------------------------------------------------

    private fun requestBotMoveIfDue() {
        val current = _state.value
        val botToMove = !current.game.isOver && current.game.position.sideToMove == current.botColor
        if (!botToMove || current.isBotThinking || current.engineError != null) return

        val gameAtRequest = current.game
        val thinkBudget = botThinkBudget(current)
        _state.update { it.copy(isBotThinking = true) }
        botJob = viewModelScope.launch {
            val startedAt = timeSource()
            val move = runEngine { botPlayer.chooseMove(gameAtRequest.position, current.bot, thinkBudget) }
            // A short pause so the reply feels like a person moving, not an instant snap.
            delay((minReplyMillis(current.timeControl) - (timeSource() - startedAt)).coerceAtLeast(0))
            _state.update { it.copy(isBotThinking = false) }
            // Ignore a reply for a position that has since changed (undo, rematch, timeout).
            if (move != null && _state.value.game === gameAtRequest) playMove(move)
        }
    }

    private fun cancelBotMove() {
        botJob?.cancel()
        botJob = null
        _state.update { it.copy(isBotThinking = false) }
    }

    /** Runs an engine call off the main thread; failures become a visible error instead of a crash. */
    private suspend fun <T> runEngine(block: suspend () -> T): T? =
        runCatchingCancellable { withContext(engineDispatcher) { block() } }
            .onFailure { e -> _state.update { it.copy(engineError = e.userMessage, isBotThinking = false) } }
            .getOrNull()

    // ---- Clock ---------------------------------------------------------------------------------

    private fun ensureTicker() {
        if (tickerJob?.isActive == true || _state.value.clock?.running == null) return
        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(TICK_MILLIS)
                onTick()
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    /**
     * Ends the game when a flag falls; otherwise refreshes the clock, but only when the shown
     * text changes (once a second, or every tenth under 20 s) to avoid needless redraws.
     */
    private fun onTick() {
        val now = timeSource()
        val current = _state.value
        val clock = current.clock ?: return
        val flagged = clock.flagged(now)
        if (flagged != null) {
            cancelBotMove()
            endGame { it.timeout(flagged) }
            return
        }
        val running = clock.running ?: return
        if (formatClock(clock.remaining(running, now)) != formatClock(clock.remaining(running, current.now))) {
            _state.update { it.copy(now = now) }
        }
    }

    companion object {
        private const val TICK_MILLIS = 100L
        private const val UNTIMED_MIN_REPLY_MILLIS = 500L

        /** In timed games the pause is at most 1/240 of the starting time (0.25 s in a 1-minute game). */
        private const val REPLY_PAUSE_DIVISOR = 240

        /** Assume this many moves are still to come when budgeting the bot's clock. */
        private const val EXPECTED_MOVES_LEFT = 30
        private const val MIN_THINK_MILLIS = 50L

        /** Bot pause before replying: half a second, shorter in fast games so it costs little clock. */
        internal fun minReplyMillis(timeControl: TimeControl?): Long = if (timeControl == null) {
            UNTIMED_MIN_REPLY_MILLIS
        } else {
            minOf(UNTIMED_MIN_REPLY_MILLIS, timeControl.initialMillis / REPLY_PAUSE_DIVISOR)
        }

        /** Search time cap for timed games: a share of the bot's remaining time plus its increment. */
        internal fun botThinkBudget(state: BotGameUiState): Long? {
            val clock = state.clock ?: return null
            val remaining = clock.remaining(state.botColor, state.now)
            return (remaining / EXPECTED_MOVES_LEFT + clock.control.incrementMillis / 2).coerceAtLeast(MIN_THINK_MILLIS)
        }

        fun undoToUsersTurn(game: Game, userColor: Color): Game {
            var result = game.undo()
            while (result.ply > 0 && result.position.sideToMove != userColor) result = result.undo()
            return result
        }

        fun factory(
            bot: BotProfile,
            userColor: Color,
            timeControl: TimeControl?,
            botPlayer: BotPlayer,
            saver: FinishedGameSaver,
            backgroundGate: BackgroundGate,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                BotGameViewModel(
                    bot,
                    userColor,
                    timeControl,
                    botPlayer,
                    saver,
                    backgroundGate = backgroundGate,
                )
            }
        }
    }
}

private fun monotonicMillis(): Long = System.nanoTime() / NANOS_PER_MILLI

private const val NANOS_PER_MILLI = 1_000_000L
