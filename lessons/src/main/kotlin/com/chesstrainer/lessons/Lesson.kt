package com.chesstrainer.lessons

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position

/** Who a lesson is for. */
enum class LessonLevel(val title: String, val audience: String) {
    BEGINNER("Beginner", "Under 1000"),
    INTERMEDIATE("Intermediate", "1000 to 1600"),
    ADVANCED("Advanced", "Over 1600"),
}

/** A short lesson: a few steps that explain an idea, test it, then play it out on the board. */
data class Lesson(
    val id: String,
    val level: LessonLevel,
    val title: String,
    val summary: String,
    val steps: List<LessonStep>,
) {
    init {
        require(id.isNotBlank()) { "Lesson id must not be blank" }
        require(title.isNotBlank()) { "Lesson $id needs a title" }
        require(steps.isNotEmpty()) { "Lesson $id needs at least one step" }
    }
}

/** One screen of a lesson, starting from [start]. */
sealed interface LessonStep {
    val start: Position
    val text: String

    /** The side shown at the bottom of the board. */
    val orientation: Color

    /** Board and text only; the user reads it and moves on. */
    data class Explain(
        override val start: Position,
        override val text: String,
        val arrows: List<Move> = emptyList(),
        override val orientation: Color = Color.WHITE,
    ) : LessonStep

    /**
     * The user must find each move of [solution]; scripted replies are played in between.
     * The user plays the side to move in [start].
     */
    data class FindMove(
        override val start: Position,
        override val text: String,
        val hint: String,
        val solution: List<SolutionStep>,
        val success: String,
    ) : LessonStep {
        override val orientation: Color get() = start.sideToMove

        init {
            require(solution.isNotEmpty()) { "A find-move step needs a solution" }
            validateLine()
        }

        /** Every accepted move and reply must be legal, and only the last step may end without a reply. */
        private fun validateLine() {
            var position = start
            solution.forEachIndexed { index, step ->
                step.accepted.forEach { require(position.isLegal(it)) { "Illegal move $it in ${position.toFen()}" } }
                position = position.play(step.mainMove)
                val reply = step.reply
                if (reply == null) {
                    require(index == solution.lastIndex) { "Only the last solution step may have no reply" }
                } else {
                    require(position.isLegal(reply)) { "Illegal reply $reply in ${position.toFen()}" }
                    position = position.play(reply)
                }
            }
        }
    }

    /** The user plays the side to move in [start] against the engine until [goal] is met or missed. */
    data class PlayOut(override val start: Position, override val text: String, val hint: String, val goal: PlayGoal) :
        LessonStep {
        override val orientation: Color get() = start.sideToMove
    }
}

/**
 * One user move of a solution: any move in [accepted] is right ([mainMove] is the one the hint shows).
 * [reply] is the opponent's scripted answer, or null at the end. A step with a reply accepts one
 * move only, since the scripted line would not fit another.
 */
data class SolutionStep(val accepted: Set<Move>, val reply: Move?) {
    init {
        require(accepted.isNotEmpty()) { "A solution step needs at least one accepted move" }
        require(reply == null || accepted.size == 1) { "A step with a scripted reply accepts one move only" }
    }

    val mainMove: Move get() = accepted.first()
}

/** What the user must achieve in a [LessonStep.PlayOut] within [maxUserMoves] of their own moves. */
sealed interface PlayGoal {
    val maxUserMoves: Int

    data class Checkmate(override val maxUserMoves: Int) : PlayGoal

    /** Promote a pawn and keep a winning position. */
    data class Promote(override val maxUserMoves: Int) : PlayGoal

    /** Avoid a lost position for this many moves. */
    data class Hold(override val maxUserMoves: Int) : PlayGoal

    /** Keep at least [minAdvantageCp] (user's view) for this many moves: convert an advantage without letting it slip. */
    data class KeepEdge(override val maxUserMoves: Int, val minAdvantageCp: Int) : PlayGoal
}
