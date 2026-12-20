package com.chesstrainer.app.feature.tutor

import com.chesstrainer.app.data.ReviewQueue
import com.chesstrainer.app.data.SavedReviews
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Square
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
import com.chesstrainer.tutor.Motif
import com.chesstrainer.tutor.TutorAnalyzer
import kotlinx.coroutines.CoroutineScope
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
class TutorViewModelTest {

    private fun move(uci: String) = requireNotNull(Move.parseUci(uci))

    private fun sq(name: String) = requireNotNull(Square.parse(name))

    /** White misses Nc7+ (fork of king and rook), plays Ke2, and Black attacks the knight. */
    private val start = Position.fromFen("r3k3/8/8/1N6/8/8/8/4K3 w - - 0 1")
    private val game = Game.new(start).play(move("e1e2")).play(move("a8a5"))

    /** Answers by position, from a table of lines and scores. */
    private class ScriptedEngine(private val lines: Map<String, Pair<List<Move>, EngineScore>>) : ChessEngine {
        override suspend fun newGame() = Unit

        override suspend fun search(position: Position, limit: SearchLimit): SearchResult {
            val (moves, score) = lines.getValue(position.toFen())
            return SearchResult(moves.first(), listOf(EngineLine(1, 18, score, moves)))
        }

        override fun close() = Unit
    }

    private val engine = ScriptedEngine(
        mapOf(
            start.toFen() to (listOf(move("b5c7"), move("e8d7"), move("c7a8")) to EngineScore.Centipawns(500)),
            game.positionAt(1).toFen() to (
                listOf(move("a8a5"), move("e2d3"), move("a5b5")) to EngineScore.Centipawns(
                    300,
                )
                ),
            game.position.toFen() to (listOf(move("b5c3")) to EngineScore.Centipawns(-200)),
        ),
    )

    private val dispatcher = StandardTestDispatcher()
    private val store = GameStore(Files.createTempDirectory("games").toFile())
    private val book = OpeningBook.parse(sequenceOf("eco\tname\tpgn"))

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(userColor: Color): TutorViewModel {
        val id = store.save(game, GameInfo("You", "Bot", userColor), "Unfinished").id
        val reviews = SavedReviews(store) { book }
        val queue = ReviewQueue(store, reviews, GameAnalyzer(engine), CoroutineScope(dispatcher))
        return TutorViewModel(id, store, reviews, queue, TutorAnalyzer(engine), dispatcher)
    }

    @Test
    fun quizThenExplanationThenSummary() = runTest(dispatcher) {
        val vm = viewModel(Color.WHITE)
        advanceUntilIdle()
        val session = assertIs<TutorUiState.Session>(vm.state.value)
        assertEquals(1, session.lessons.size)
        assertEquals(Motif.FORK, session.current.moment.missed.motif)
        assertEquals("Move 1: you missed a fork", session.current.notes.headline)

        vm.onSquareTap(sq("e1"))
        vm.onSquareTap(sq("d1"))
        val quiz = assertIs<MomentPhase.Quiz>(assertIs<TutorUiState.Session>(vm.state.value).phase)
        assertEquals(1, quiz.wrongTries)
        assertEquals("Kd1", quiz.lastWrong)

        vm.showHint()
        assertTrue(assertIs<TutorUiState.Session>(vm.state.value).current.hint.contains("knight on b5"))

        vm.onSquareTap(sq("b5"))
        vm.onSquareTap(sq("c7"))
        val explained = assertIs<TutorUiState.Session>(vm.state.value)
        assertEquals(MomentPhase.Explained(solved = true), explained.phase)

        vm.stepLine(1)
        val stepped = assertIs<TutorUiState.Session>(vm.state.value)
        assertEquals(move("b5c7"), stepped.boardLastMove)
        vm.stepLine(10)
        assertEquals(3, (assertIs<TutorUiState.Session>(vm.state.value).phase as MomentPhase.Explained).lineStep)

        vm.next()
        val finished = assertIs<TutorUiState.Session>(vm.state.value)
        assertTrue(finished.isFinished)
        assertEquals(Motif.FORK, finished.summary.single().guide.motif)
    }

    @Test
    fun twoWrongGuessesShowTheAnswer() = runTest(dispatcher) {
        val vm = viewModel(Color.WHITE)
        advanceUntilIdle()
        repeat(TutorViewModel.MAX_TRIES) {
            vm.onSquareTap(sq("e1"))
            vm.onSquareTap(sq("d1"))
        }
        assertEquals(MomentPhase.Explained(solved = false), assertIs<TutorUiState.Session>(vm.state.value).phase)
    }

    @Test
    fun noSeriousErrorsMeansACleanGame() = runTest(dispatcher) {
        val vm = viewModel(Color.BLACK)
        advanceUntilIdle()
        assertIs<TutorUiState.CleanGame>(vm.state.value)
    }
}
