package com.chesstrainer.tutor

import com.chesstrainer.core.model.PieceType
import com.chesstrainer.tutor.Wording.describe

/**
 * What on the board showed that a plan was due, as the player could have seen it before moving.
 * Each clue states something checked on the position, never the engine's opinion.
 */
internal object PlanClues {

    /** The clue for [advice]; null when the plan has no visible sign worth naming. */
    fun clue(moment: TutorMoment, advice: PlanAdvice): String? {
        val before = moment.before
        val from = moment.bestMove.from
        val color = moment.review.color
        val square = advice.square.name
        return when (advice.plan) {
            Plan.RECAPTURE -> "Your opponent had just captured on $square. After a capture, look at the recapture first."

            Plan.CASTLE -> "Your king was still in the centre while castling was possible."

            Plan.KING_ACTIVITY ->
                "Only ${pieceCount(moment)} pieces besides kings and pawns were left, so your king was safe to come forward."

            Plan.PASSED_PAWN ->
                "Your pawn on ${from.name} had no enemy pawn in front of it or on the files beside it: a passed pawn."

            Plan.TRADE_WHEN_AHEAD ->
                "You were ${Wording.pawns(BoardVision.materialLead(before, color))} ahead, so trades were in your favour."

            Plan.OUTPOST -> "No enemy pawn could ever attack $square, and one of your pawns guarded it."

            Plan.OPEN_FILE -> "The ${square.first()}-file had none of your pawns on it. Rooks belong on files like that."

            Plan.DEVELOP -> "Your ${describe(from, before)} had not moved yet."

            Plan.CENTER -> "The centre square $square was free for a pawn."

            Plan.ACTIVATE_PIECE ->
                "Your ${describe(from, before)} controlled only ${advice.mobilityBefore} squares: your least active piece."

            Plan.DEFEND_THREAT, Plan.WIN_PAWN -> null
        }
    }

    private fun pieceCount(moment: TutorMoment): Int =
        moment.before.pieces().count { (_, piece) -> piece.type != PieceType.KING && piece.type != PieceType.PAWN }
}
