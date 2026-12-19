package com.chesstrainer.app.feature.lesson

import com.chesstrainer.app.feature.learn.LessonProgressStore
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.EngineLine
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.engine.SearchLimit
import com.chesstrainer.engine.SearchResult
import com.chesstrainer.lessons.LessonCatalog
import com.chesstrainer.lessons.LessonStep
import com.chesstrainer.lessons.PlayOutVerdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LessonViewModelTest {

    /** Plays the first legal move and reports [score] for the side to move. */
    private class FixedEngine(var score: EngineScore = EngineScore.Mate(-5)) : ChessEngine {
        override suspend fun newGame() = Unit
        override suspend fun search(position: Position, limit: SearchLimit): SearchResult {
            val move = position.legalMoves().first()
            return SearchResult(move, listOf(EngineLine(1, 10, score, listOf(move))))
        }
        override fun close() = Unit
    }

    private class MemoryProgress : LessonProgressStore {
        override val completed: StateFlow<Set<String>> = MutableStateFlow(emptySet())
        val marked = mutableListOf<String>()
        override fun markCompleted(lessonId: String) {
            marked += lessonId
        }
    }

    private lateinit var dispatcher: TestDispatcher
    private val engine = FixedEngine()
    private val progress = MemoryProgress()

    @BeforeTest
    fun setUp() {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(lessonId: String) =
        LessonViewModel(assertNotNull(LessonCatalog.byId(lessonId)), engine, progress, engineDispatcher = dispatcher)

    private fun LessonViewModel.move(from: String, to: String) {
        onSquareTap(Square.parse(from)!!)
        onSquareTap(Square.parse(to)!!)
    }

    @Test
    fun explainStepAllowsNextButNoMoves() = runTest(dispatcher) {
        val vm = viewModel("forks")
        assertIs<LessonStep.Explain>(vm.state.value.step)
        assertTrue(vm.state.value.isStepDone)
        vm.move("b5", "c7")
        assertEquals(0, vm.state.value.game.ply)
    }

    @Test
    fun wrongMoveIsRejectedAndRightMoveSolvesTheStep() = runTest(dispatcher) {
        val vm = viewModel("forks")
        vm.next()
        vm.move("e1", "d2")
        assertEquals(0, vm.state.value.game.ply)
        assertEquals(FeedbackTone.BAD, vm.state.value.feedback?.tone)
        vm.move("b5", "c7")
        assertTrue(vm.state.value.isStepDone)
        assertEquals(FeedbackTone.GOOD, vm.state.value.feedback?.tone)
    }

    @Test
    fun scriptedReplyFollowsACorrectMove() = runTest(dispatcher) {
        val vm = viewModel("greek-gift")
        vm.next()
        vm.move("d3", "h7")
        assertFalse(vm.state.value.canMove, "Waits for the reply")
        advanceUntilIdle()
        assertEquals(2, vm.state.value.game.ply)
        assertTrue(vm.state.value.canMove)
    }

    @Test
    fun hintShowsTheExpectedMoveAsAnArrow() = runTest(dispatcher) {
        val vm = viewModel("forks")
        vm.next()
        vm.showHint()
        assertEquals("b5c7", vm.state.value.arrows.single().toUci())
    }

    @Test
    fun playOutLetsTheEngineReplyAndFailsWhenTheWinIsLost() = runTest(dispatcher) {
        val vm = viewModel("rook-ladder")
        vm.next()
        advanceUntilIdle()
        vm.move("h1", "h5")
        advanceUntilIdle()
        assertEquals(2, vm.state.value.game.ply, "Engine replied")
        engine.score = EngineScore.Centipawns(0) // engine now sees no win for the user
        vm.move("a1", "a2")
        advanceUntilIdle()
        val playing = assertIs<StepState.Playing>(vm.state.value.stepState)
        assertIs<PlayOutVerdict.Failed>(playing.verdict)
        assertTrue(vm.state.value.isStepFailed)
        vm.retry()
        assertEquals(0, vm.state.value.game.ply)
    }

    @Test
    fun finishingTheLastStepRecordsTheLesson() = runTest(dispatcher) {
        val vm = viewModel("outposts")
        repeat(vm.state.value.lesson.steps.size) { vm.next() }
        assertTrue(vm.state.value.isFinished)
        assertEquals(listOf("outposts"), progress.marked)
    }
}
