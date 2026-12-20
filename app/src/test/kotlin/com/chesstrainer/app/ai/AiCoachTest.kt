package com.chesstrainer.app.ai

import com.chesstrainer.tutor.CoachBrief
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AiCoachTest {

    private val brief = CoachBrief(
        facts = listOf("The student played Kd1.", "The engine's best move was Nc7+."),
        allowedMoves = setOf("Kd1", "Nc7"),
        allowedSquares = setOf("d1", "c7", "e8", "a8"),
    )

    private class FakeModel(private val answer: String) : TextModel {
        var calls = 0
        var closed = false

        override fun generate(system: String, question: String): String = answer.also { calls++ }

        override fun cancel() = Unit

        override fun close() {
            closed = true
        }
    }

    private fun coach(model: FakeModel, active: CoachModelSpec? = CoachModels.QWEN3_0_6B) = AiCoach(
        availability = { active },
        modelFile = { File(it.fileName) },
        loader = { model },
        io = StandardTestDispatcher(),
        log = { _, _ -> },
    )

    private val good = "Kd1 walked into a fork. Nc7+ hits the king on e8 and the rook on a8 at once, so look for knight jumps."

    @Test
    fun checkedTextIsReturned(): Unit = runTest {
        val model = FakeModel(good)
        val coach = AiCoach(
            { CoachModels.QWEN3_0_6B },
            { File(it.fileName) },
            { model },
            null,
            StandardTestDispatcher(testScheduler),
            { _, _ -> },
        )
        assertEquals(good, coach.explain(brief))
        assertEquals(1, model.calls)
    }

    @Test
    fun inventedMovesAreThrownAway(): Unit = runTest {
        val model = FakeModel(good.replace("Nc7+", "Qh5+"))
        val coach = AiCoach(
            { CoachModels.QWEN3_0_6B },
            { File(it.fileName) },
            { model },
            null,
            StandardTestDispatcher(testScheduler),
            { _, _ -> },
        )
        assertNull(coach.explain(brief))
    }

    @Test
    fun nothingIsAskedWithoutAModel(): Unit = runTest {
        val model = FakeModel(good)
        val coach = coach(model, active = null)
        assertNull(coach.explain(brief))
        assertEquals(0, model.calls)
    }

    @Test
    fun releaseClosesTheModel(): Unit = runTest {
        val model = FakeModel(good)
        val coach = AiCoach(
            { CoachModels.QWEN3_0_6B },
            { File(it.fileName) },
            { model },
            null,
            StandardTestDispatcher(testScheduler),
            { _, _ -> },
        )
        coach.explain(brief)
        coach.releaseSoon()
        assertTrue(model.closed)
    }

    @Test
    fun aNoteWrittenOnceIsReadFromDiskAfterwards(): Unit = runTest {
        val dir = java.nio.file.Files.createTempDirectory("notes").toFile()
        val first = FakeModel(good)
        val io = StandardTestDispatcher(testScheduler)
        AiCoach({ CoachModels.QWEN3_0_6B }, { File(it.fileName) }, { first }, CoachNoteCache(dir), io, { _, _ -> }).explain(
            brief,
        )
        val second = FakeModel(good)
        val again = AiCoach(
            { CoachModels.QWEN3_0_6B },
            { File(it.fileName) },
            { second },
            CoachNoteCache(dir),
            io,
            { _, _ -> },
        )
        assertEquals(good, again.explain(brief))
        assertEquals(0, second.calls)
        dir.deleteRecursively()
    }

    @Test
    fun recommendsTheModelThePhoneCanHold() {
        assertEquals(CoachModels.QWEN3_1_7B, CoachModels.recommendedFor(8L shl 30))
        assertEquals(CoachModels.QWEN3_0_6B, CoachModels.recommendedFor(4L shl 30))
        assertEquals(CoachModels.QWEN3_0_6B, CoachModels.recommendedFor(0))
    }
}
