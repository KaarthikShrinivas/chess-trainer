package com.chesstrainer.app.feature.tutor

import androidx.compose.foundation.layout.size
import com.chesstrainer.app.feature.game.MoveInputState
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position
import com.chesstrainer.tutor.CoachNotes
import com.chesstrainer.tutor.CoachScript
import com.chesstrainer.tutor.Motif
import com.chesstrainer.tutor.PatternCount
import com.chesstrainer.tutor.PatternGuide
import com.chesstrainer.tutor.Plan
import com.chesstrainer.tutor.SpotClues
import com.chesstrainer.tutor.SpotHint
import com.chesstrainer.tutor.TheoryCard
import com.chesstrainer.tutor.TheoryLibrary
import com.chesstrainer.tutor.TutorMoment

/** What the tutor screen shows. */
sealed interface TutorUiState {
    data object Loading : TutorUiState

    /** The side the player had is unknown: they pick it. [white] and [black] are the players' names. */
    data class ChooseSide(val white: String, val black: String) : TutorUiState

    /** Waiting for another game's analysis to finish first. */
    data object Queued : TutorUiState

    /** The game has no review yet: the engine is checking every move first. */
    data class Reviewing(val done: Int, val total: Int) : TutorUiState

    /** The tutor is studying the key moments in depth. */
    data class Studying(val done: Int, val total: Int) : TutorUiState

    data class Failed(val message: String) : TutorUiState

    /** The player made no notable error in this game. */
    data object CleanGame : TutorUiState

    data class Session(
        val lessons: List<MomentLesson>,
        val index: Int = 0,
        val phase: MomentPhase = MomentPhase.Quiz(),
        val input: MoveInputState = MoveInputState.Idle,
        val orientation: Color,
        val summary: List<PatternCount>,
        /** Whole-game advice for the summary: accuracy, weakest phase, threats, focus. */
        val advice: List<String> = emptyList(),
        val isFinished: Boolean = false,
        /** In-depth lesson (theory and training) instead of the quick lesson. */
        val inDepth: Boolean = false,
    ) : TutorUiState {
        val current: MomentLesson get() = lessons[index]
        val isLastMoment: Boolean get() = index == lessons.lastIndex

        /** Position on the board: the moment itself while quizzing, the best line while explaining. */
        val boardPosition: Position
            get() = when (val p = phase) {
                is MomentPhase.Quiz -> current.moment.before
                is MomentPhase.Explained -> current.linePosition(p.lineStep)
            }

        /** The move that led to [boardPosition], for the last-move highlight. */
        val boardLastMove: Move?
            get() = (phase as? MomentPhase.Explained)?.lineStep?.takeIf { it > 0 }?.let {
                current.moment.best.moves[
                    it -
                        1,
                ]
            }

        val canMove: Boolean get() = phase is MomentPhase.Quiz && !isFinished
    }
}

/**
 * One key moment with the coach's notes.
 *
 * @property spot how the best move could have been spotted over the board.
 */
data class MomentLesson(val moment: TutorMoment, val notes: CoachNotes, val spot: SpotHint) {
    /** The chess theory behind this moment's pattern or plan, for the in-depth lesson. */
    val theory: TheoryCard get() = TheoryLibrary.of(notes.guide)

    val lineLength: Int get() = moment.best.moves.size

    /** A nudge towards the answer: the pattern to look for and the piece that starts it. */
    val hint: String
        get() {
            val from = moment.bestMove.from
            val pieceName = moment.before.pieceAt(from)?.type?.name?.lowercase() ?: "piece"
            val piece = "your $pieceName on ${from.name}"
            return when {
                moment.missed.motif == Motif.WINS_MATERIAL -> "Look for a way to win material, starting with $piece."
                moment.missed.motif.isTactical -> "Look for a ${patternName()}, starting with $piece."
                moment.plan?.plan == Plan.DEFEND_THREAT -> "First ask: what is your opponent threatening? Then look at $piece."
                moment.plan != null -> "Think about the plan (${planName()}), starting with $piece."
                else -> "Think about what $piece could do better."
            }
        }

    private fun patternName(): String = PatternGuide.of(moment.missed.motif).name.lowercase()

    private fun planName(): String = moment.plan?.let { PatternGuide.of(it.plan).name.lowercase() }.orEmpty()

    /** Position after the first [plies] moves of the best line. */
    fun linePosition(plies: Int): Position =
        moment.best.moves.take(plies).fold(moment.before) { position, move -> position.play(move) }
}

/** Builds a lesson with its coach's notes and board clues. */
fun lessonOf(moment: TutorMoment): MomentLesson {
    val notes = CoachScript.notesFor(moment)
    return MomentLesson(moment, notes, SpotClues.of(moment))
}

/** Which kind of lesson the tutor gives; remembered between sessions. */
class TutorModeSetting(val isInDepth: () -> Boolean, val setInDepth: (Boolean) -> Unit) {
    companion object {
        /** Always the quick lesson; for tests and previews. */
        val QUICK = TutorModeSetting({ false }, {})
    }
}

/** Where the player is within one moment. */
sealed interface MomentPhase {
    /** "Find the better move". [wrongTries] counts misses; [lastWrong] is the last one, for feedback. */
    data class Quiz(val wrongTries: Int = 0, val lastWrong: String? = null, val hintShown: Boolean = false) :
        MomentPhase

    /** The answer is shown. [solved] when the player found it; [lineStep] plies of the best line are played on the board. */
    data class Explained(val solved: Boolean, val lineStep: Int = 0) : MomentPhase
}
