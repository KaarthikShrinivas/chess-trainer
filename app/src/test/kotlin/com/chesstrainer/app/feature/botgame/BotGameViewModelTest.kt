package com.chesstrainer.app.feature.botgame

import com.chesstrainer.app.feature.game.HistoryStep
import com.chesstrainer.app.feature.games.FinishedGameSaver
import com.chesstrainer.bots.BotCatalog
import com.chesstrainer.bots.BotMoveSelector
import com.chesstrainer.bots.BotPlayer
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.game.GameStatus
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.EngineException
import com.chesstrainer.engine.EngineLine
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.engine.SearchLimit
import com.chesstrainer.engine.SearchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BotGameViewModelTest {

    /** Always answers with the first legal move, or fails while [failing] is set. */
    private class FirstMoveEngine : ChessEngine {
        var failing = false
        override suspend fun newGame() = Unit
        override suspend fun search(position: Position, limit: SearchLimit): SearchResult {
            if (failing) throw EngineException("boom")
            val move = position.legalMoves().first()
            return SearchResult(move, listOf(EngineLine(1, 1, EngineScore.Centipawns(0), listOf(move))))
        }
        override fun close() = Unit
    }

    private lateinit var dispatcher: TestDispatcher
    private val engine = FirstMoveEngine()
    private val strongestBot = BotCatalog.all.last() // never plays random moves

    @BeforeTest
    fun setUp() {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val savedGames = mutableListOf<String>()
    private val saver = FinishedGameSaver { _, _, termination ->
        savedGames += termination
        "id-${savedGames.size}"
    }

    private fun viewModel(userColor: Color, timeControl: TimeControl? = null) = BotGameViewModel(
        bot = strongestBot,
        userColor = userColor,
        timeControl = timeControl,
        botPlayer = BotPlayer(engine, BotMoveSelector(Random(0))),
        saver = saver,
        engineDispatcher = dispatcher,
        timeSource = { dispatcher.scheduler.currentTime },
    )

    private fun BotGameViewModel.move(from: String, to: String) {
        onSquareTap(Square.parse(from)!!)
        onSquareTap(Square.parse(to)!!)
    }

    @Test
    fun botRepliesAfterUserMove() = runTest(dispatcher) {
        val vm = viewModel(Color.WHITE)
        advanceUntilIdle()
        vm.move("e2", "e4")
        assertTrue(vm.state.value.isBotThinking)
        advanceUntilIdle()
        assertEquals(2, vm.state.value.game.ply)
        assertFalse(vm.state.value.isBotThinking)
        assertEquals("Your move", vm.state.value.statusText)
    }

    @Test
    fun botMovesFirstWhenUserIsBlack() = runTest(dispatcher) {
        val vm = viewModel(Color.BLACK)
        advanceUntilIdle()
        assertEquals(1, vm.state.value.game.ply)
        assertTrue(vm.state.value.isUsersTurn)
    }

    @Test
    fun ignoresTapsDuringBotTurn() = runTest(dispatcher) {
        val vm = viewModel(Color.BLACK)
        vm.move("e2", "e4") // white is the bot
        advanceUntilIdle()
        assertEquals(1, vm.state.value.game.ply)
        assertNull(vm.state.value.input.selected)
    }

    @Test
    fun undoTakesBackUserMoveAndBotReply() = runTest(dispatcher) {
        val vm = viewModel(Color.WHITE)
        advanceUntilIdle()
        vm.move("e2", "e4")
        advanceUntilIdle()
        vm.undo()
        advanceUntilIdle()
        assertEquals(0, vm.state.value.game.ply)
    }

    @Test
    fun engineFailureShowsErrorAndRetryRecovers() = runTest(dispatcher) {
        val vm = viewModel(Color.WHITE)
        advanceUntilIdle()
        engine.failing = true
        vm.move("e2", "e4")
        advanceUntilIdle()
        assertNotNull(vm.state.value.engineError)
        assertTrue(vm.state.value.statusText.startsWith("Engine problem"))

        engine.failing = false
        vm.retryEngine()
        advanceUntilIdle()
        assertNull(vm.state.value.engineError)
        assertEquals(2, vm.state.value.game.ply)
    }

    @Test
    fun resignEndsGameAsLoss() = runTest(dispatcher) {
        val vm = viewModel(Color.WHITE)
        advanceUntilIdle()
        vm.resign()
        assertTrue(vm.state.value.game.isOver)
        assertEquals("${strongestBot.name} won by resignation", vm.state.value.statusText)
    }

    @Test
    fun timedGameRunsClocksAndDisablesUndo() = runTest(dispatcher) {
        val vm = viewModel(Color.WHITE, TimeControl(60))
        advanceUntilIdle()
        vm.move("e2", "e4")
        advanceTimeBy(1_000) // bot replies after its short pause
        runCurrent()
        val state = vm.state.value
        assertEquals(2, state.game.ply)
        assertFalse(state.canUndo)
        assertEquals(Color.WHITE, state.clock?.running)
        assertEquals("0:59", state.clockFor(Color.BLACK)?.text)
        vm.resign() // stops the ticker so the test can finish
    }

    @Test
    fun userLosesOnTime() = runTest(dispatcher) {
        val vm = viewModel(Color.WHITE, TimeControl(60))
        advanceUntilIdle()
        vm.move("e2", "e4")
        advanceTimeBy(61_000)
        runCurrent()
        val state = vm.state.value
        assertEquals(GameStatus.TIMEOUT, state.game.status)
        assertEquals(GameResult.BLACK_WINS, state.game.result)
        assertNull(state.clock?.running)
        assertEquals("${strongestBot.name} won on time", state.statusText)
    }

    @Test
    fun botReplyPauseIsShortInFastGames() {
        assertEquals(500, BotGameViewModel.minReplyMillis(null))
        assertEquals(250, BotGameViewModel.minReplyMillis(TimeControl(60)))
        assertEquals(500, BotGameViewModel.minReplyMillis(TimeControl(600)))
    }

    @Test
    fun browsingHistoryKeepsGameAndTapReturnsToLive() = runTest(dispatcher) {
        val vm = viewModel(Color.WHITE)
        advanceUntilIdle()
        vm.move("e2", "e4")
        advanceUntilIdle()
        vm.onGoToPly(1)
        assertTrue(vm.state.value.isViewingHistory)
        assertEquals(2, vm.state.value.game.ply)

        vm.onSquareTap(Square.parse("d2")!!) // only returns to live, does not select
        assertFalse(vm.state.value.isViewingHistory)
        assertNull(vm.state.value.input.selected)

        vm.onHistoryStep(HistoryStep.FIRST)
        assertEquals(0, vm.state.value.history.shownPly(vm.state.value.game.ply))
        vm.onHistoryStep(HistoryStep.LAST)
        assertFalse(vm.state.value.isViewingHistory)
    }

    @Test
    fun finishedGameIsSavedOnceAndOffersReview() = runTest(dispatcher) {
        val vm = viewModel(Color.WHITE)
        advanceUntilIdle()
        vm.resign()
        advanceUntilIdle()
        assertEquals(listOf("Resignation"), savedGames)
        assertEquals("id-1", vm.state.value.savedGameId)
        vm.resign() // already over: nothing new is saved
        advanceUntilIdle()
        assertEquals(1, savedGames.size)
    }
}
