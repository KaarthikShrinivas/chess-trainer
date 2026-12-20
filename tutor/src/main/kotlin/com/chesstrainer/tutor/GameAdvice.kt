package com.chesstrainer.tutor

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.review.GameReview
import com.chesstrainer.review.MoveClass
import kotlin.math.roundToInt

/** The phase of a game, judged from the board. */
enum class GamePhase(val label: String, val tip: String) {
    OPENING("opening", "In the first moves, develop a new piece each move, fight for the centre and castle early."),
    MIDDLEGAME(
        "middlegame",
        "Before each move, look at your opponent's checks, captures and threats, then at your own.",
    ),
    ENDGAME("endgame", "In the endgame, bring your king forward and push your passed pawns."),
}

/** A few sentences of whole-game advice for the end of a tutor session. All wording is the app's own. */
object GameAdvice {

    /**
     * @param moments the tutor's key moments for [userColor].
     * @return two to four sentences: accuracy, where the game was lost, overlooked threats and what to focus on.
     */
    fun build(game: Game, review: GameReview, userColor: Color, moments: List<TutorMoment>): List<String> =
        listOfNotNull(
            accuracyText(review, userColor),
            phaseText(game, review, userColor),
            threatText(moments),
            focusText(moments),
        )

    /** The phase where [userColor] lost the most winning chances; null when no phase cost much. */
    fun worstPhase(game: Game, review: GameReview, userColor: Color): GamePhase? = review.moves
        .filter { it.color == userColor && it.ply <= game.ply }
        .groupBy { phaseOf(game, it.ply) }
        .mapValues { (_, moves) -> moves.sumOf { (it.winBefore - it.winAfter).coerceAtLeast(0.0) } }
        .filterValues { it >= MIN_PHASE_LOSS }
        .maxByOrNull { it.value }
        ?.key

    private fun phaseOf(game: Game, ply: Int): GamePhase {
        val before = game.positionAt(ply - 1)
        return when {
            PlanFinder.isOpening(before) -> GamePhase.OPENING
            PlanFinder.isEndgame(before) -> GamePhase.ENDGAME
            else -> GamePhase.MIDDLEGAME
        }
    }

    private fun accuracyText(review: GameReview, userColor: Color): String? {
        val accuracy = review.accuracy(userColor)?.roundToInt() ?: return null
        val errors = listOf(MoveClass.BLUNDER to "blunder", MoveClass.MISTAKE to "mistake", MoveClass.MISS to "miss")
            .mapNotNull { (moveClass, word) ->
                review.count(userColor, moveClass).takeIf { it > 0 }?.let {
                    plural(
                        it,
                        word,
                    )
                }
            }
        val tail = if (errors.isEmpty()) " with no serious errors" else ", with ${Wording.joined(errors)}"
        return "Your accuracy was $accuracy%$tail."
    }

    private fun phaseText(game: Game, review: GameReview, userColor: Color): String? {
        val phase = worstPhase(game, review, userColor) ?: return null
        return "Most of your chances slipped away in the ${phase.label}. ${phase.tip}"
    }

    private fun threatText(moments: List<TutorMoment>): String? {
        val ignored = moments.count { it.threatWasIgnored() }
        if (ignored == 0) return null
        val times = if (ignored == 1) "Once" else "$ignored times"
        return "$times your opponent's threat was already on the board when you moved: " +
            "after each of their moves, ask what it wants to do next."
    }

    private fun focusText(moments: List<TutorMoment>): String? {
        val generic = PatternGuide.of(Motif.POSITIONAL).id
        val top = CoachScript.summary(moments).firstOrNull { it.guide.id != generic } ?: return null
        return "Focus for your next games: ${top.guide.name.lowercase()}."
    }

    private fun plural(count: Int, word: String): String = if (count ==
        1
    ) {
        "1 $word"
    } else {
        "$count ${word}${if (word.endsWith(
                "s",
            )
        ) {
            "es"
        } else {
            "s"
        }}"
    }

    /** Winning chances (0..1) a phase must cost before it is called out. */
    private const val MIN_PHASE_LOSS = 0.2
}

/** True when the opponent's punishing reply was already threatened before the player's move. */
fun TutorMoment.threatWasIgnored(): Boolean {
    val threatFirst = threatLine?.moves?.firstOrNull() ?: return false
    return threat != null && punished != null && threatFirst == reply.moves.firstOrNull()
}
