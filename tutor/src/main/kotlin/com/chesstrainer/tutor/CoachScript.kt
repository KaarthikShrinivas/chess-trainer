package com.chesstrainer.tutor

import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import com.chesstrainer.review.MoveClass
import kotlin.math.roundToInt

/**
 * What the coach says about one moment.
 *
 * @property headline short title, such as "Move 14: a fork was there".
 * @property whatWentWrong why the played move was a problem.
 * @property betterIdea what the best move does.
 * @property guide the pattern to learn from this moment.
 * @property guideFromOpponent true when [guide] is the opponent's pattern the player overlooked.
 */
data class CoachNotes(
    val headline: String,
    val whatWentWrong: String,
    val betterIdea: String,
    val guide: PatternGuide,
    val guideFromOpponent: Boolean,
)

/** One pattern to practise, with how often it came up in the game. */
data class PatternCount(val guide: PatternGuide, val count: Int)

/** Turns a [TutorMoment] into the coach's plain-language notes. All wording is the app's own. */
object CoachScript {

    fun notesFor(moment: TutorMoment): CoachNotes {
        val learnFrom = learningMotif(moment)
        return CoachNotes(
            headline = headline(moment, learnFrom),
            whatWentWrong = whatWentWrong(moment),
            betterIdea = betterIdea(moment),
            guide = PatternGuide.of(learnFrom.motif),
            guideFromOpponent = learnFrom !== moment.missed,
        )
    }

    /** The patterns from all moments, most frequent first, for the end-of-session summary. */
    fun summary(moments: List<TutorMoment>): List<PatternCount> = moments
        .map { learningMotif(it).motif }
        .groupingBy { it }
        .eachCount()
        .map { (motif, count) -> PatternCount(PatternGuide.of(motif), count) }
        .sortedWith(compareByDescending<PatternCount> { it.count }.thenBy { it.guide.motif.ordinal })

    /** The player's missed tactic when there was one; otherwise the opponent's tactic they allowed. */
    private fun learningMotif(moment: TutorMoment): MotifHit {
        val punished = moment.punished
        return if (!moment.missed.motif.isTactical && punished != null) punished else moment.missed
    }

    // ---- Headline -----------------------------------------------------------------------------

    private fun headline(moment: TutorMoment, learnFrom: MotifHit): String {
        val prefix = "Move ${moveNumber(moment)}"
        val missedIt = learnFrom === moment.missed
        return when {
            !learnFrom.motif.isTactical -> "$prefix: a better plan was there"
            learnFrom.motif == Motif.WINS_MATERIAL && missedIt -> "$prefix: you could have won material"
            learnFrom.motif == Motif.WINS_MATERIAL -> "$prefix: this lost material"
            missedIt -> "$prefix: you missed a ${nameOf(learnFrom)}"
            else -> "$prefix: this allowed a ${nameOf(learnFrom)}"
        }
    }

    private fun nameOf(hit: MotifHit): String = PatternGuide.of(hit.motif).name.lowercase()

    private fun moveNumber(moment: TutorMoment): Int = moment.before.fullmoveNumber

    // ---- What went wrong ------------------------------------------------------------------------

    private fun whatWentWrong(moment: TutorMoment): String {
        val played = moment.review.san
        val punished = moment.punished ?: return quietProblem(moment)
        val reply = moment.reply
        val after = reply.start
        val keySan = movesUpTo(reply, punished.moveIndex)
        val targets = punished.targets.map { describe(it, linePosition(reply, punished.moveIndex + 1)) }
        return when (punished.motif) {
            Motif.MATE, Motif.BACK_RANK_MATE ->
                "$played allowed a forced mate${mateText(punished.mateIn)}, starting with ${reply.san.first()}."

            Motif.FREE_PIECE ->
                "$played left your ${describe(punished.square, after)} without enough protection. Your opponent can take it with $keySan."

            Motif.FORK -> "After $played, your opponent can fork your ${joined(targets)} with $keySan."

            Motif.PIN -> "After $played, your opponent can pin your ${targets.firstOrNull()} with $keySan."

            Motif.SKEWER -> "After $played, your opponent can skewer your ${joined(targets)} with $keySan."

            Motif.DISCOVERED_ATTACK -> "After $played, your opponent has a discovered attack on your ${joined(targets)} with $keySan."

            Motif.PROMOTION -> "After $played, your opponent can push a pawn through to promote."

            Motif.WINS_MATERIAL ->
                "After $played, your opponent wins about ${pawns(punished.materialGain)} by force, starting with $keySan."

            Motif.POSITIONAL -> quietProblem(moment)
        }
    }

    private fun quietProblem(moment: TutorMoment): String {
        val drop = ((moment.review.winBefore - moment.review.winAfter) * PERCENT).roundToInt()
        val played = moment.review.san
        return when (moment.review.moveClass) {
            MoveClass.MISS -> "$played let a winning chance slip: the position was better than this move made it."

            MoveClass.BLUNDER ->
                "$played threw away about $drop% of your winning chances. " +
                    "There is no single trick; the position simply got much worse."

            MoveClass.MISTAKE -> "$played cost about $drop% of your winning chances."

            else -> "$played was a small slip, about $drop% of your winning chances."
        }
    }

    // ---- Better idea --------------------------------------------------------------------------

    private fun betterIdea(moment: TutorMoment): String {
        val best = moment.best
        val hit = moment.missed
        val first = best.san.first()
        val keySan = best.san.getOrNull(hit.moveIndex) ?: first
        val setup = if (hit.moveIndex >
            0
        ) {
            "$first prepares it: after ${best.san.take(hit.moveIndex).joinToString(" ")}, "
        } else {
            ""
        }
        val atKey = linePosition(best, hit.moveIndex + 1)
        val targets = hit.targets.map { describe(it, atKey) }
        val idea = when (hit.motif) {
            Motif.MATE -> return "$first starts a forced mate${mateText(hit.mateIn)}: ${best.san.joinToString(" ")}."

            Motif.BACK_RANK_MATE ->
                return "$first leads to mate on the back rank${mateText(hit.mateIn)}: ${best.san.joinToString(" ")}. " +
                    "The king is trapped behind its own pawns."

            Motif.FORK -> "$keySan forks the ${joined(targets)}."

            Motif.PIN -> "$keySan pins the ${targets.first()} to the ${targets.last()} behind it."

            Motif.SKEWER -> "$keySan attacks the ${targets.first()}; once it moves, the ${targets.last()} behind it falls."

            Motif.DISCOVERED_ATTACK ->
                "$keySan clears the way for your ${describe(hit.square, atKey)}, which now hits the ${joined(targets)}."

            Motif.FREE_PIECE -> "$keySan simply wins the ${describe(hit.square, moment.before)}, which was not protected enough."

            Motif.PROMOTION -> "$keySan pushes the pawn through to promote."

            Motif.WINS_MATERIAL -> return "$first wins about ${pawns(hit.materialGain)} by force: ${best.san.joinToString(
                " ",
            )}."

            Motif.POSITIONAL -> return "$first was the engine's choice. The main line runs ${best.san.joinToString(" ")}."
        }
        return if (setup.isEmpty()) {
            "$first was much stronger: $idea"
        } else {
            setup +
                idea.replaceFirstChar { it.lowercase() }
        }
    }

    // ---- Wording helpers ------------------------------------------------------------------------

    /** "knight on f3"; just the square name when it is empty. */
    private fun describe(square: Square?, position: Position): String {
        square ?: return "piece"
        val piece = position.pieceAt(square) ?: return square.name
        return "${piece.type.name.lowercase()} on ${square.name}"
    }

    /** Position after the first [plies] moves of [line]. */
    private fun linePosition(line: EngineLineSan, plies: Int): Position =
        line.moves.take(plies).fold(line.start) { position, move -> position.play(move) }

    /** "Nxe5", or "Bxf7+ Kf8, then Bg5" when the pattern comes later in the line. */
    private fun movesUpTo(line: EngineLineSan, index: Int): String {
        val key = line.san.getOrNull(index) ?: return line.san.firstOrNull().orEmpty()
        return if (index == 0) key else "${line.san.take(index).joinToString(" ")}, then $key"
    }

    private fun joined(parts: List<String>): String = when (parts.size) {
        0 -> "pieces"
        1 -> parts.first()
        else -> parts.dropLast(1).joinToString(", ") + " and " + parts.last()
    }

    private fun mateText(mateIn: Int?): String = mateIn?.let { " in $it" }.orEmpty()

    private fun pawns(count: Int): String = if (count == 1) "a pawn" else "$count pawns of material"

    private const val PERCENT = 100
}
