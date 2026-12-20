package com.chesstrainer.app.feature.style

import com.chesstrainer.app.data.SavedReviews
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.EngineLine
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.engine.SearchLimit
import com.chesstrainer.engine.SearchResult
import com.chesstrainer.gamestore.GameInfo
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.review.GameAnalyzer
import com.chesstrainer.review.OpeningBook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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
class PlayStyleViewModelTest {

    private object FlatEngine : ChessEngine {
        override suspend fun newGame() = Unit
        override suspend fun search(position: Position, limit: SearchLimit): SearchResult {
            val move = position.legalMoves().first()
            return SearchResult(move, listOf(EngineLine(1, 1, EngineScore.Centipawns(0), listOf(move))))
        }
        override fun close() = Unit
    }

    private val dispatcher = StandardTestDispatcher()
    private val store = GameStore(Files.createTempDirectory("style").toFile())
    private val book = OpeningBook.parse(sequenceOf("eco\tname\tpgn", "C20\tKing's Pawn Game\t1. e4 e5"))
    private val reviews = SavedReviews(store) { book }
    private val game = listOf("e4", "e5", "Bc4", "Nc6", "Qh5", "Nf6", "Qxf7#").fold(Game.new()) { g, s ->
        g.playSan(s)!!
    }

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun saveGames(count: Int) = repeat(count) {
        store.save(
            game,
            GameInfo("You", "Bot", Color.WHITE),
            "Checkmate",
        )
    }

    private fun viewModel() = PlayStyleViewModel(store, reviews, GameAnalyzer(FlatEngine), { book }, io = dispatcher)

    @Test
    fun asksForMoreGamesBelowTheMinimum(): Unit = runTest(dispatcher) {
        saveGames(3)
        store.save(game, GameInfo("A", "B", userColor = null), "Checkmate") // side unknown: not counted
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(PlayStyleUiState.NotEnoughGames(have = 3, need = 10), vm.state.value)
    }

    @Test
    fun buildsProfileAndAnalysesUnreviewedGames(): Unit = runTest(dispatcher) {
        saveGames(10)
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(10, assertIs<PlayStyleUiState.Ready>(vm.state.value).unreviewed)

        vm.analyseUnreviewed()
        advanceUntilIdle()
        val ready = assertIs<PlayStyleUiState.Ready>(vm.state.value)
        assertEquals(0, ready.unreviewed)
        assertEquals(10, ready.report.metrics.reviewedGames)
        // The quick analysis never stands in for a game's full review.
        assertTrue(store.list().none { it.hasReview })
    }
}
