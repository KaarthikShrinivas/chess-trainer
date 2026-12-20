package com.chesstrainer.tutor

import com.chesstrainer.review.MoveClass
import com.chesstrainer.tutor.Wording.describe
import com.chesstrainer.tutor.Wording.joined
import com.chesstrainer.tutor.Wording.linePosition
import com.chesstrainer.tutor.Wording.mateText
import com.chesstrainer.tutor.Wording.movesUpTo
import com.chesstrainer.tutor.Wording.pawns
import kotlin.math.roundToInt

/**
 * What the coach says about one moment.
 *
 * @property headline short title, such as "Move 14: a fork was there".
 * @property whatWentWrong why the played move was a problem.
 * @property betterIdea what the best move does.
 * @property guide the pattern or plan to learn from this moment.
 * @property guideFromOpponent true when [guide] is the opponent's pattern the player overlooked.
 * @property threat what the opponent was threatening before the move, e.g. "... a fork with Nc2+"; null when nothing.
 */
data class CoachNotes(
    val headline: String,
    val whatWentWrong: String,
    val betterIdea: String,
    val guide: PatternGuide,
    val guideFromOpponent: Boolean,
    val threat: String? = null,
)

/** One pattern to practise, with how often it came up in the game. */
data class PatternCount(val guide: PatternGuide, val count: Int)

/** Turns a [TutorMoment] into the coach's plain-language notes. All wording is the app's own. */
object CoachScript {

    fun notesFor(moment: TutorMoment): CoachNotes {
        val focus = focusOf(moment)
        return CoachNotes(
            headline = headline(moment, focus),
            whatWentWrong = whatWentWrong(moment),
            betterIdea = betterIdea(moment),
            guide = focus.guide,
            guideFromOpponent = focus.fromOpponent,
            threat = PlanScript.threatText(moment)
                ?.takeIf { moment.threatWasIgnored() }
                ?.let { "Before your move, your opponent was threatening $it." },
        )
    }

    /** The patterns and plans from all moments, most frequent first (ties in game order), for the summary. */
    fun summary(moments: List<TutorMoment>): List<PatternCount> = moments
        .map { focusOf(it).guide }
        .groupBy { it.id }
        .map { (_, guides) -> PatternCount(guides.first(), guides.size) }
        .sortedByDescending { it.count }

    /** What this moment teaches: the missed tactic, else the opponent's tactic, else the plan, else the quiet best move. */
    private data class Focus(val guide: PatternGuide, val hit: MotifHit?, val plan: Plan?, val fromOpponent: Boolean)

    private fun focusOf(moment: TutorMoment): Focus {
        val punished = moment.punished
        val plan = moment.plan?.plan
        return when {
            moment.missed.motif.isTactical -> Focus(PatternGuide.of(moment.missed.motif), moment.missed, null, false)
            punished != null -> Focus(PatternGuide.of(punished.motif), punished, null, true)
            plan != null -> Focus(PatternGuide.of(plan), null, plan, false)
            else -> Focus(PatternGuide.of(moment.missed.motif), moment.missed, null, false)
        }
    }

    // ---- Headline -----------------------------------------------------------------------------

    private fun headline(moment: TutorMoment, focus: Focus): String {
        val prefix = "Move ${moment.before.fullmoveNumber}"
        val hit = focus.hit
        return when {
            focus.plan != null -> "$prefix: ${PlanScript.headline(focus.plan)}"
            hit == null || !hit.motif.isTactical -> "$prefix: a stronger move was there"
            hit.motif == Motif.WINS_MATERIAL && !focus.fromOpponent -> "$prefix: you could have won material"
            hit.motif == Motif.WINS_MATERIAL -> "$prefix: this lost material"
            !focus.fromOpponent -> "$prefix: you missed a ${focus.guide.name.lowercase()}"
            else -> "$prefix: this allowed a ${focus.guide.name.lowercase()}"
        }
    }

    // ---- What went wrong ------------------------------------------------------------------------

    private fun whatWentWrong(moment: TutorMoment): String {
        val punished = moment.punished ?: return quietProblem(moment)
        return punishedText(moment, punished) + alreadyThreatened(moment)
    }

    private fun punishedText(moment: TutorMoment, punished: MotifHit): String {
        val played = moment.review.san
        val reply = moment.reply
        val keySan = movesUpTo(reply, punished.moveIndex)
        val targets = punished.targets.map { describe(it, linePosition(reply, punished.moveIndex + 1)) }
        return when (punished.motif) {
            Motif.MATE, Motif.BACK_RANK_MATE ->
                "$played allowed a forced mate${mateText(punished.mateIn)}, starting with ${reply.san.first()}."

            Motif.FREE_PIECE ->
                "$played left your ${describe(punished.square, reply.start)} without enough protection. " +
                    "Your opponent can take it with $keySan."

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

    /** " Your opponent was already threatening this ..." when the punishing move was the threat before the move. */
    private fun alreadyThreatened(moment: TutorMoment): String {
        if (!moment.threatWasIgnored()) return ""
        return " Your opponent was already threatening this before your move, and ${moment.review.san} did nothing about it."
    }

    /** No tactic punished the move: say how much it cost, and how the opponent answers it. */
    private fun quietProblem(moment: TutorMoment): String {
        val review = moment.review
        val played = review.san
        val verdict = when (review.moveClass) {
            MoveClass.MISS -> "$played let a winning chance slip"
            MoveClass.BLUNDER -> "$played was a serious error"
            MoveClass.MISTAKE -> "$played was a mistake"
            else -> "$played was a small slip"
        }
        val change = "your winning chances went from ${percent(review.winBefore)}% to ${percent(review.winAfter)}%"
        val cause = if (moment.missed.motif.isTactical) ", because it missed the idea below" else ""
        val answer = moment.reply.san.take(REPLY_PREVIEW).takeIf { it.isNotEmpty() && !moment.missed.motif.isTactical }
            ?.let { " The engine's best answer to it: ${it.joinToString(" ")}." }
            .orEmpty()
        return "$verdict: $change$cause.$answer"
    }

    private fun percent(chance: Double): Int = (chance * PERCENT).roundToInt()

    // ---- Better idea --------------------------------------------------------------------------

    private fun betterIdea(moment: TutorMoment): String {
        val hit = moment.missed
        val plan = moment.plan
        if (!hit.motif.isTactical && plan != null) return PlanScript.betterIdea(moment, plan)
        val best = moment.best
        val first = best.san.first()
        val idea = when (hit.motif) {
            Motif.MATE -> return "$first starts a forced mate${mateText(hit.mateIn)}: ${Wording.line(best)}."

            Motif.BACK_RANK_MATE ->
                return "$first leads to mate on the back rank${mateText(hit.mateIn)}: ${Wording.line(best)}. " +
                    "The king is trapped behind its own pawns."

            Motif.WINS_MATERIAL -> return "$first wins about ${pawns(hit.materialGain)} by force: ${Wording.line(best)}."

            Motif.POSITIONAL ->
                return "$first was the engine's choice, keeping your winning chances at about ${percent(
                    moment.review.winBefore,
                )}%. " +
                    "The main line runs ${Wording.line(best)}."

            else -> tacticIdea(moment, hit)
        }
        val setup = if (hit.moveIndex >
            0
        ) {
            "$first prepares it: after ${best.san.take(hit.moveIndex).joinToString(" ")}, "
        } else {
            ""
        }
        return if (setup.isEmpty()) {
            "$first was much stronger: $idea"
        } else {
            setup +
                idea.replaceFirstChar { it.lowercase() }
        }
    }

    /** One sentence on the key move of a fork, pin, skewer, discovery, loose piece or promotion. */
    private fun tacticIdea(moment: TutorMoment, hit: MotifHit): String {
        val best = moment.best
        val keySan = best.san.getOrNull(hit.moveIndex) ?: best.san.first()
        val atKey = linePosition(best, hit.moveIndex + 1)
        val targets = hit.targets.map { describe(it, atKey) }
        return when (hit.motif) {
            Motif.FORK -> "$keySan forks the ${joined(targets)}."

            Motif.PIN -> "$keySan pins the ${targets.first()} to the ${targets.last()} behind it."

            Motif.SKEWER -> "$keySan attacks the ${targets.first()}; once it moves, the ${targets.last()} behind it falls."

            Motif.DISCOVERED_ATTACK ->
                "$keySan clears the way for your ${describe(hit.square, atKey)}, which now hits the ${joined(targets)}."

            Motif.FREE_PIECE -> "$keySan simply wins the ${describe(hit.square, moment.before)}, which was not protected enough."

            else -> "$keySan pushes the pawn through to promote."
        }
    }

    private const val PERCENT = 100

    /** Plies of the opponent's answer quoted after a quiet error. */
    private const val REPLY_PREVIEW = 4
}
