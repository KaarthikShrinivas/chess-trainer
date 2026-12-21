package com.chesstrainer.tutor

import com.chesstrainer.core.model.Move
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.lessons.Lesson
import com.chesstrainer.lessons.LessonCatalog
import com.chesstrainer.lessons.LessonLevel
import com.chesstrainer.lessons.LessonStep
import com.chesstrainer.lessons.PlayGoal
import com.chesstrainer.lessons.SolutionStep

/**
 * Turns one tutor moment into an in-depth training lesson that plays in the lesson screen:
 * the theory behind the idea, why it worked in the player's game, how to spot it, then practice:
 * the player's own position, the same idea from their other games, the matching lesson's exercises,
 * and finally a play-out against the engine from their game.
 *
 * Every answer comes from Stockfish: saved engine lines for the player's positions, and the lesson
 * exercises that scripts/lessons/verify.py checked.
 */
object TrainingBuilder {

    /** Positions from the player's other games with the same idea. */
    const val MAX_GAME_DRILLS = 2

    /** Exercises taken from the matching lesson. */
    const val MAX_LESSON_DRILLS = 2

    fun build(id: String, moment: TutorMoment, otherMoments: List<TutorMoment>): Lesson {
        val notes = CoachScript.notesFor(moment)
        val guide = notes.guide
        val theory = TheoryLibrary.of(guide)
        val steps = buildList {
            addAll(TheorySteps.of(moment, notes, theory, SpotClues.of(moment)))
            add(Drills.ownPosition(moment))
            addAll(drillsFromGames(guide, moment, otherMoments).map(Drills::fromGame))
            addAll(Drills.fromLesson(guide.lessonId))
            playOut(moment)?.let(::add)
        }
        return Lesson(
            id = id,
            level = LessonLevel.INTERMEDIATE,
            title = "Train: ${guide.name}",
            summary = guide.idea,
            steps = steps,
        )
    }

    /** Moments from other games that teach the same pattern or plan; [moment] itself is left out. */
    fun drillsFromGames(guide: PatternGuide, moment: TutorMoment, candidates: List<TutorMoment>): List<TutorMoment> =
        candidates
            .filter { it.before != moment.before && CoachScript.notesFor(it).guide.id == guide.id }
            .take(MAX_GAME_DRILLS)

    /**
     * Play on from the player's position against the engine: mate when the engine saw one, otherwise
     * keep most of the advantage for [PLAY_OUT_MOVES] moves. None when the score is unknown.
     */
    private fun playOut(moment: TutorMoment): LessonStep.PlayOut? {
        val goal = when (val score = moment.bestScore) {
            is EngineScore.Mate -> if (score.moves > 0) PlayGoal.Checkmate(score.moves + MATE_SLACK) else return null
            is EngineScore.Centipawns -> PlayGoal.KeepEdge(PLAY_OUT_MOVES, edgeToKeep(score.value))
            null -> return null
        }
        val text = when {
            goal is PlayGoal.Checkmate -> "Now finish it against Stockfish from your game: mate within ${goal.maxUserMoves} moves."

            (moment.bestScore as? EngineScore.Centipawns)?.value.let { it != null && it >= PAWN_CP } ->
                "Now play it out against Stockfish from your game. Keep your advantage for $PLAY_OUT_MOVES moves."

            else -> "Now play on against Stockfish from your game for $PLAY_OUT_MOVES moves without letting your position get worse."
        }
        return LessonStep.PlayOut(moment.before, text, hint = "Start with ${moment.best.san.first()}.", goal = goal)
    }

    /** Half of a big advantage, or the score minus a pawn for a small one. */
    private fun edgeToKeep(centipawns: Int): Int =
        if (centipawns >= BIG_EDGE_CP) centipawns / 2 else centipawns - PAWN_CP

    private const val PLAY_OUT_MOVES = 6
    private const val MATE_SLACK = 2
    private const val BIG_EDGE_CP = 200
    private const val PAWN_CP = 100
}

/** The teaching part of a training lesson. */
private object TheorySteps {

    fun of(moment: TutorMoment, notes: CoachNotes, theory: TheoryCard, spot: SpotHint): List<LessonStep> {
        val color = moment.review.color
        val keyIndex = Drills.keyIndex(moment)
        val keyMove = moment.best.moves[keyIndex]
        val atKey = Wording.linePosition(moment.best, keyIndex)
        val inGame = notes.betterIdea.substringBefore(MAIN_LINE).trim()
        return listOf(
            LessonStep.Explain(
                moment.before,
                paragraphs("${notes.guide.name}: the idea", theory.principle),
                orientation = color,
            ),
            LessonStep.Explain(
                atKey,
                paragraphs("Why it works", theory.whyItWorks, "In your game: $inGame"),
                arrows = listOf(keyMove),
                orientation = color,
            ),
            LessonStep.Explain(
                moment.before,
                paragraphs(
                    "How to spot it",
                    spot.clues.joinToString(LINE) { "• $it" },
                    "When to look for it: ${theory.whenToLook}",
                    "Common mistake: ${theory.commonMistake}",
                ),
                orientation = color,
            ),
        )
    }

    /** Paragraphs separated by a blank line, as the lesson screen shows them. */
    private fun paragraphs(vararg parts: String): String = parts.joinToString(LINE.repeat(2))

    private const val MAIN_LINE = " The main line runs "
    private const val LINE = "\n"
}

/** Find-the-move exercises built from engine lines and lessons. */
private object Drills {

    /** User moves asked for in one exercise, at most. */
    private const val MAX_USER_MOVES = 3

    fun ownPosition(moment: TutorMoment): LessonStep.FindMove =
        findMove(moment, "Your turn: play the idea from your game, all the way through.")

    fun fromGame(moment: TutorMoment): LessonStep.FindMove =
        findMove(moment, "The same idea from another of your games (move ${moment.before.fullmoveNumber}). Find it.")

    /** The find-the-move exercises of the lesson for this pattern, if it has one. */
    fun fromLesson(lessonId: String?): List<LessonStep.FindMove> {
        val lesson = lessonId?.let(LessonCatalog::byId) ?: return emptyList()
        return lesson.steps.filterIsInstance<LessonStep.FindMove>().take(TrainingBuilder.MAX_LESSON_DRILLS)
    }

    /** Where the idea lands in the best line: the player's move that creates the pattern (0 for plans). */
    fun keyIndex(moment: TutorMoment): Int {
        val index = moment.missed.moveIndex.takeIf { moment.missed.motif.isTactical } ?: 0
        return if (index % 2 == 0 && index < moment.best.moves.size) index else 0
    }

    private fun findMove(moment: TutorMoment, text: String): LessonStep.FindMove {
        val piece = Wording.describe(moment.bestMove.from, moment.before)
        return LessonStep.FindMove(
            start = moment.before,
            text = text,
            hint = "Start with your $piece.",
            solution = solution(moment),
            success = "Well found. ${moment.best.san.first()} was the engine's choice.",
        )
    }

    /**
     * The player's moves of the best line up to one move past the key move, with the engine's replies
     * scripted in between. The last step has no reply.
     */
    private fun solution(moment: TutorMoment): List<SolutionStep> {
        val moves = moment.best.moves
        val lastUserIndex = minOf(keyIndex(moment) + 2, (MAX_USER_MOVES - 1) * 2, lastEven(moves.size - 1))
        return (0..lastUserIndex step 2).map { index ->
            val reply: Move? = moves.getOrNull(index + 1).takeIf { index < lastUserIndex }
            SolutionStep(setOf(moves[index]), reply)
        }
    }

    private fun lastEven(index: Int): Int = index - index % 2
}
