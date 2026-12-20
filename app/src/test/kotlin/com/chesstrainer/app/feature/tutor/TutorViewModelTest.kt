package com.chesstrainer.app.feature.tutor

import com.chesstrainer.app.data.JobJournal
import com.chesstrainer.app.data.ReviewQueue
import com.chesstrainer.app.data.SavedReviews
import com.chesstrainer.app.data.TutorQueue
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
import com.chesstrainer.tutor.CoachBrief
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
import kotlin.test.assertNull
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

        var searches = 0

        override suspend fun search(position: Position, limit: SearchLimit): SearchResult {
            searches++
            val (moves, score) = lines[position.toFen()] ?: return SearchResult(null, emptyList())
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

    private val reviews = SavedReviews(store) { book }
    private val tutorQueue by lazy {
        val scope = CoroutineScope(dispatcher)
        TutorQueue(
            store,
            reviews,
            ReviewQueue(store, reviews, GameAnalyzer(engine), scope),
            TutorAnalyzer(engine),
            scope,
        )
    }

    private fun saveGame(userColor: Color?): String =
        store.save(game, GameInfo("You", "Bot", userColor), "Unfinished").id

    private fun viewModel(userColor: Color?, username: String = ""): TutorViewModel = viewModel(
        saveGame(userColor),
        username,
    )

    private fun viewModel(id: String, username: String = "", voice: CoachVoice = CoachVoice.None): TutorViewModel =
        TutorViewModel(id, store, reviews, tutorQueue, { username }, voice, inDepthMode, dispatcher)

    private var inDepth = false
    private val inDepthMode = TutorModeSetting({ inDepth }, { inDepth = it })

    /** Stands in for the AI coach: answers with [answer] and records the facts it was given. */
    private class FakeVoice(private val answer: String?) : CoachVoice {
        val briefs = mutableListOf<CoachBrief>()
        override val isAvailable = true

        override suspend fun explain(brief: CoachBrief): String? = answer.also { briefs += brief }
    }

    @Test
    fun aiCoachWritesTheExplanationFromCheckedFacts() = runTest(dispatcher) {
        val voice = FakeVoice("Your king walked into a fork. Nc7+ hits the king and the rook at once.")
        val vm = viewModel(saveGame(Color.WHITE), voice = voice)
        advanceUntilIdle()
        assertNull(assertIs<TutorUiState.Session>(vm.state.value).currentAiNote, "the quick lesson never asks the AI")
        assertTrue(voice.briefs.isEmpty())

        vm.setInDepth(true)
        advanceUntilIdle()
        assertTrue(inDepth, "choice is remembered")
        val session = assertIs<TutorUiState.Session>(vm.state.value)
        assertEquals(
            AiNote.Ready("Your king walked into a fork. Nc7+ hits the king and the rook at once."),
            session.currentAiNote,
        )
        val facts = voice.briefs.single().facts
        assertTrue(facts.any { it.startsWith("The engine's best move was Nc7+") }, facts.toString())
        assertTrue(facts.any { it.startsWith("Clue on the board:") }, facts.toString())
        assertTrue(session.current.spot.clues.isNotEmpty())
    }

    @Test
    fun noAiTextKeepsTheTemplate() = runTest(dispatcher) {
        inDepth = true
        val vm = viewModel(saveGame(Color.WHITE), voice = FakeVoice(null))
        advanceUntilIdle()
        assertNull(assertIs<TutorUiState.Session>(vm.state.value).currentAiNote)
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
        assertEquals("fork", finished.summary.single().guide.id)
        assertTrue(finished.advice.isNotEmpty())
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
    fun savedSessionOpensWithoutTheEngine() = runTest(dispatcher) {
        val id = saveGame(Color.WHITE)
        viewModel(id)
        advanceUntilIdle()
        assertTrue(store.load(id)!!.hasTutor)
        val searches = engine.searches
        val again = viewModel(id)
        advanceUntilIdle()
        assertIs<TutorUiState.Session>(again.state.value)
        assertEquals(searches, engine.searches)
    }

    @Test
    fun unknownSideIsAskedThenCoached() = runTest(dispatcher) {
        val vm = viewModel(userColor = null)
        advanceUntilIdle()
        assertEquals(TutorUiState.ChooseSide("You", "Bot"), vm.state.value)
        vm.chooseSide(Color.WHITE)
        advanceUntilIdle()
        assertEquals(Color.WHITE, assertIs<TutorUiState.Session>(vm.state.value).orientation)
    }

    @Test
    fun savedUsernamePicksTheSide() = runTest(dispatcher) {
        val vm = viewModel(userColor = null, username = "@bot")
        advanceUntilIdle()
        assertIs<TutorUiState.CleanGame>(vm.state.value)
    }

    @Test
    fun unfinishedTutorJobResumesOnStart() = runTest(dispatcher) {
        val id = saveGame(Color.WHITE)
        val journal = JobJournal(Files.createTempDirectory("jobs").resolve("tutor-jobs.txt").toFile())
        journal.add("$id\tWHITE")
        val scope = CoroutineScope(dispatcher)
        val queue = TutorQueue(
            store,
            reviews,
            ReviewQueue(store, reviews, GameAnalyzer(engine), scope),
            TutorAnalyzer(engine),
            scope,
            journal,
        )
        queue.resumeUnfinished()
        advanceUntilIdle()
        assertEquals(Color.WHITE, queue.saved(id)?.userColor)
        assertTrue(journal.entries().isEmpty())
    }

    @Test
    fun noSeriousErrorsMeansACleanGame() = runTest(dispatcher) {
        val vm = viewModel(Color.BLACK)
        advanceUntilIdle()
        assertIs<TutorUiState.CleanGame>(vm.state.value)
    }
}
