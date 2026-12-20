package com.chesstrainer.tutor

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.tutor.ClueGeometry.isDefended
import com.chesstrainer.tutor.Wording.describe
import com.chesstrainer.tutor.Wording.joined

/**
 * How a player could have spotted the best move over the board, without calculating.
 *
 * @property clues what on this board pointed to the move, most telling first (at most [SpotClues.MAX_CLUES]).
 * @property habit the thinking habit that finds moves like this one in any game.
 */
data class SpotHint(val clues: List<String>, val habit: String)

/**
 * Finds the visible signs that point to the best move: a threat from the opponent's last move,
 * a defender that just walked away, a piece of yours in danger, loose or lined-up enemy pieces,
 * a bare king, the plan the position asks for, and whether the move is forcing.
 * Static checks on the board only; every clue names pieces that are really there.
 */
object SpotClues {

    const val MAX_CLUES = 3

    fun of(moment: TutorMoment): SpotHint {
        val enemy = moment.review.color.opposite
        val walkedAway = defenderWalkedAway(moment, enemy)
        val clues = listOfNotNull(
            threatClue(moment),
            blunderCheckClue(moment),
            walkedAway?.text,
            lineUpClue(moment),
            inDangerClue(moment),
            looseClue(moment, enemy, exclude = walkedAway?.square),
            kingClue(moment, enemy),
            moment.plan?.let { PlanClues.clue(moment, it) },
            forcingClue(moment),
        ).distinct().ifEmpty { listOf(quietClue(moment)) }
        return SpotHint(clues.take(MAX_CLUES), habit(moment))
    }

    // ---- Clues ------------------------------------------------------------------------------------

    /** The opponent's last move threatened something and the player did not ask what. */
    private fun threatClue(moment: TutorMoment): String? {
        if (!moment.threatWasIgnored()) return null
        val threat = PlanScript.threatText(moment) ?: return null
        val last = moment.opponentLast?.san?.let { "$it was a threat" } ?: "Your opponent had a threat"
        return "$last: ${threat.removePrefix("to ")}. Asking \"what does that move want?\" finds it."
    }

    /** The played move allowed a tactic that a look at the opponent's forcing replies would have found. */
    private fun blunderCheckClue(moment: TutorMoment): String? {
        val punished = moment.punished ?: return null
        if (moment.threatWasIgnored()) return null
        val reply = moment.reply.san.firstOrNull() ?: return null
        val result = BLUNDER_RESULT[punished.motif] ?: "winning material"
        return "Blunder check: after ${moment.review.san}, your opponent's reply $reply leads to $result. " +
            "Before you let go of a piece, look at their checks and captures."
    }

    private data class Clue(val text: String, val square: Square)

    /** The opponent's last move took away the only defender of a piece the best move goes after. */
    private fun defenderWalkedAway(moment: TutorMoment, enemy: Color): Clue? {
        val last = moment.opponentLast ?: return null
        val square = ClueGeometry.targetsOfBestMove(moment).firstOrNull { target ->
            val piece = moment.before.pieceAt(target)
            piece != null && piece.type != PieceType.KING &&
                !isDefended(moment.before, target, enemy) &&
                last.before.pieceAt(target) == piece &&
                isDefended(last.before, target, enemy)
        } ?: return null
        val text = "Your opponent's last move, ${last.san}, left their ${describe(square, moment.before)} " +
            "without a defender. After every move, ask what it stopped guarding."
        return Clue(text, square)
    }

    /** One of the player's pieces was attacked and under-defended, the best move saves it, the played move did not. */
    private fun inDangerClue(moment: TutorMoment): String? {
        val square = ClueGeometry.savedByBestMove(moment) ?: return null
        return "Your ${describe(square, moment.before)} was attacked and not defended enough. " +
            "Check your own pieces for danger before looking for ideas."
    }

    /** An enemy piece the best move takes or attacks had no defender at all. */
    private fun looseClue(moment: TutorMoment, enemy: Color, exclude: Square?): String? {
        val square = ClueGeometry.targetsOfBestMove(moment).firstOrNull { target ->
            target != exclude &&
                moment.before.pieceAt(target)?.type.let { it != null && it != PieceType.KING } &&
                !isDefended(moment.before, target, enemy)
        } ?: return null
        return "Their ${describe(square, moment.before)} had no defender. Loose pieces are the first thing to look for."
    }

    /** The best move hits two enemy pieces standing on one line, or in one knight's or pawn's reach. */
    private fun lineUpClue(moment: TutorMoment): String? {
        val hit = moment.missed
        val atKey = Wording.linePosition(moment.best, hit.moveIndex + 1)
        val names = hit.targets.take(2).map { describe(it, atKey) }
        return when {
            hit.targets.size >= 2 && hit.motif == Motif.FORK ->
                "Their ${joined(names)} could both be hit from one square. Two pieces close together invite a fork."

            hit.targets.size >= 2 && hit.motif in LINE_MOTIFS -> lineText(names)

            else -> ClueGeometry.linedUpAfterBestMove(moment)?.let { (front, back) ->
                val after = moment.before.play(moment.bestMove)
                lineText(listOf(describe(front, after), describe(back, after)))
            }
        }
    }

    private fun lineText(names: List<String>) =
        "Their ${joined(names)} stood on the same line. When two enemy pieces line up, look for a pin or skewer."

    /** The enemy king, still at home, had little pawn cover and the best line starts with checks. */
    private fun kingClue(moment: TutorMoment, enemy: Color): String? {
        val king = moment.before.kingSquare(enemy) ?: return null
        if (!ClueGeometry.isAtHome(king, enemy) || !ClueGeometry.bestLineChecksEarly(moment)) return null
        val shield = ClueGeometry.pawnShield(moment.before, king, enemy)
        if (shield > THIN_SHIELD) return null
        val cover = if (shield == 0) "no pawns" else "only one pawn"
        return "Their king on ${king.name} had $cover in front of it, so checks were likely to hurt."
    }

    /** What kind of forcing move it is, so the player knows which moves to scan first; null for quiet moves. */
    private fun forcingClue(moment: TutorMoment): String? {
        val first = moment.best.san.first()
        val attacked = ClueGeometry.worthwhileTargets(moment)
        return when {
            first.endsWith("+") || first.endsWith("#") -> "$first is a check. Checks come first when you scan: they leave few replies."

            "x" in first -> "$first is a capture. Count attackers and defenders on that square before you dismiss it."

            attacked != null -> "$first attacks their ${describe(attacked, moment.before.play(moment.bestMove))}. " +
                "Threats come next after checks and captures."

            else -> null
        }
    }

    private fun quietClue(moment: TutorMoment): String =
        "${moment.best.san.first()} is a quiet move. When nothing is forcing, look for your least active piece."

    // ---- Habit -------------------------------------------------------------------------------------

    private fun habit(moment: TutorMoment): String = when {
        moment.threatWasIgnored() -> "Before every move, ask what your opponent's last move threatens."
        moment.missed.motif.isTactical -> "Scan checks, captures and threats for both sides before you choose a quiet move."
        moment.plan != null -> "When nothing is forcing, find your worst-placed piece and ask where it would do more."
        else -> "Compare your top two or three candidate moves instead of playing the first one that looks fine."
    }

    private const val THIN_SHIELD = 1

    /** What the opponent's punishing reply does, by pattern. */
    private val BLUNDER_RESULT = mapOf(
        Motif.MATE to "a mating attack",
        Motif.BACK_RANK_MATE to "mate on the back rank",
        Motif.FORK to "a fork",
        Motif.PIN to "a pin",
        Motif.SKEWER to "a skewer",
        Motif.DISCOVERED_ATTACK to "a discovered attack",
        Motif.FREE_PIECE to "winning a loose piece",
        Motif.PROMOTION to "a pawn promoting",
    )
    private val LINE_MOTIFS = setOf(Motif.PIN, Motif.SKEWER, Motif.DISCOVERED_ATTACK)
}
