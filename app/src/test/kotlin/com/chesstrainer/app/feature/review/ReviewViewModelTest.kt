package com.chesstrainer.app.feature.review

import androidx.lifecycle.viewModelScope
import com.chesstrainer.app.data.JobJournal
import com.chesstrainer.app.data.ReviewJob
import com.chesstrainer.app.data.ReviewQueue
import com.chesstrainer.app.data.SavedReviews
import com.chesstrainer.app.feature.game.HistoryStep
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.EngineLine
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.engine.SearchLimit
import com.chesstrainer.engine.SearchResult
import com.chesstrainer.gamestore.ExtraFile
import com.chesstrainer.gamestore.GameInfo
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.review.GameAnalyzer
import com.chesstrainer.review.OpeningBook
import com.chesstrainer.review.ReviewCodec
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewViewModelTest {

    private class CountingEngine : ChessEngine {
        var searches = 0

        /** Searches wait for this, so a test can look at the screen mid-review. */
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun newGame() = Unit
        override suspend fun search(position: Position, limit: SearchLimit): SearchResult {
            gate?.await()
            searches++
            val move = position.legalMoves().first()
            return SearchResult(move, listOf(EngineLine(1, 10, EngineScore.Centipawns(15), listOf(move))))
        }
        override fun close() = Unit
    }

    private val dispatcher = StandardTestDispatcher()
    private val store = GameStore(Files.createTempDirectory("games").toFile())
    private val engine = CountingEngine()
    private val book = OpeningBook.parse(
        sequenceOf("eco\tname\tpgn", "B00\tKing's Pawn\t1. e4", "C20\tKing's Pawn Game\t1. e4 e5"),
    )

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun savedGameId(): String {
        val game = listOf("e4", "e5", "Nf3").fold(Game.new()) { g, s -> g.playSan(s)!! }.resign(Color.BLACK)
        return store.save(game, GameInfo("You", "Dax", Color.WHITE), "Resignation").id
    }

    private val reviews = SavedReviews(store) { book }
    private val queue = ReviewQueue(store, reviews, GameAnalyzer(engine), CoroutineScope(dispatcher))

    private fun viewModel(id: String) = ReviewViewModel(id, store, queue, reviews, dispatcher)

    @Test
    fun analysesOnceThenReusesSavedReview() = runTest(dispatcher) {
        val id = savedGameId()
        val first = viewModel(id)
        advanceUntilIdle()
        val ready = assertIs<ReviewUiState.Ready>(first.state.value)
        assertEquals(3, ready.review.moves.size)
        assertEquals("King's Pawn Game", ready.review.opening?.name)
        assertEquals(4, engine.searches)
        assertTrue(store.load(id)!!.hasReview)

        val second = viewModel(id)
        advanceUntilIdle()
        assertIs<ReviewUiState.Ready>(second.state.value)
        assertEquals(4, engine.searches) // no new engine work
    }

    @Test
    fun reviewKeepsRunningAfterTheScreenIsLeft() = runTest(dispatcher) {
        val id = savedGameId()
        val gate = CompletableDeferred<Unit>().also { engine.gate = it }
        val vm = viewModel(id)
        runCurrent()
        assertIs<ReviewUiState.Analyzing>(vm.state.value)
        vm.viewModelScope.cancel() // the player leaves the screen
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(ReviewJob.Done, queue.jobs.value[id])
        assertTrue(store.load(id)!!.hasReview)

        queue.request(id) // already reviewed: no new engine work
        advanceUntilIdle()
        assertEquals(4, engine.searches)
    }

    @Test
    fun unfinishedReviewResumesWhereItStopped() = runTest(dispatcher) {
        val id = savedGameId()
        val firstTwo = GameAnalyzer(engine).evaluate(reviews.gameOf(store.load(id)!!)!!).take(2)
        engine.searches = 0
        store.saveExtra(id, ExtraFile.REVIEW_PROGRESS, ReviewCodec.encode(firstTwo))
        val journal = JobJournal(Files.createTempDirectory("jobs").resolve("review-jobs.txt").toFile())
        journal.add(id)

        // A fresh queue, as after Android closed the app.
        val resumed = ReviewQueue(store, reviews, GameAnalyzer(engine), CoroutineScope(dispatcher), journal)
        resumed.resumeUnfinished()
        advanceUntilIdle()

        assertEquals(ReviewJob.Done, resumed.jobs.value[id])
        assertEquals(2, engine.searches) // 5 positions, 2 saved, final position needs no engine
        assertTrue(journal.entries().isEmpty())
        assertEquals(null, store.loadExtra(id, ExtraFile.REVIEW_PROGRESS))
    }

    @Test
    fun navigatesMovesAndReportsMissingGame() = runTest(dispatcher) {
        val vm = viewModel(savedGameId())
        advanceUntilIdle()
        vm.onHistoryStep(HistoryStep.FORWARD)
        assertEquals(1, (vm.state.value as ReviewUiState.Ready).shownPly)
        vm.onHistoryStep(HistoryStep.LAST)
        assertEquals(3, (vm.state.value as ReviewUiState.Ready).shownPly)

        val missing = viewModel("000000000000001-00")
        advanceUntilIdle()
        assertIs<ReviewUiState.Failed>(missing.state.value)
    }
}
