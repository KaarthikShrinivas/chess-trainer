package com.chesstrainer.lessons

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position

/** Compact builders for lesson content. Malformed content fails at start-up and in tests. */
internal class LessonBuilder(
    private val id: String,
    private val level: LessonLevel,
    private val title: String,
    private val summary: String,
) {

    private val steps = mutableListOf<LessonStep>()

    fun explain(fen: String, text: String, arrows: List<String> = emptyList(), orientation: Color = Color.WHITE) {
        steps += LessonStep.Explain(Position.fromFen(fen), text, arrows.map(::uci), orientation)
    }

    /** [solution] pairs: accepted moves ("e2e4" or "e2e4|d2d4") and the scripted reply, if any. */
    fun findMove(fen: String, text: String, hint: String, solution: List<Pair<String, String?>>, success: String) {
        val line = solution.map { (accepted, reply) ->
            SolutionStep(accepted.split('|').map(::uci).toCollection(LinkedHashSet()), reply?.let(::uci))
        }
        steps += LessonStep.FindMove(Position.fromFen(fen), text, hint, line, success)
    }

    fun playOut(fen: String, text: String, hint: String, goal: PlayGoal) {
        steps += LessonStep.PlayOut(Position.fromFen(fen), text, hint, goal)
    }

    fun build(): Lesson = Lesson(id, level, title, summary, steps.toList())
}

internal fun lesson(
    id: String,
    level: LessonLevel,
    title: String,
    summary: String,
    steps: LessonBuilder.() -> Unit,
): Lesson = LessonBuilder(id, level, title, summary).apply(steps).build()

private fun uci(text: String): Move = requireNotNull(Move.parseUci(text)) { "Bad UCI move: $text" }
