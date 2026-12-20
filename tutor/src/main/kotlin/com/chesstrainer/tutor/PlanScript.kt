package com.chesstrainer.tutor

import com.chesstrainer.tutor.Wording.pieceName

/** The coach's words for strategic plans. All wording is the app's own. */
internal object PlanScript {

    /** Short headline ending, such as "time to castle". */
    fun headline(plan: Plan): String = when (plan) {
        Plan.DEFEND_THREAT -> "your opponent's threat came first"
        Plan.WIN_PAWN -> "a pawn was there to win"
        Plan.RECAPTURE -> "take back first"
        Plan.CASTLE -> "time to castle"
        Plan.KING_ACTIVITY -> "bring your king in"
        Plan.PASSED_PAWN -> "push the passed pawn"
        Plan.TRADE_WHEN_AHEAD -> "trade when ahead"
        Plan.OUTPOST -> "a strong outpost was there"
        Plan.OPEN_FILE -> "take the open file"
        Plan.DEVELOP -> "develop a piece"
        Plan.CENTER -> "claim the centre"
        Plan.ACTIVATE_PIECE -> "improve your worst piece"
    }

    /** What the best move does, in plan terms, followed by the engine's main line. */
    fun betterIdea(moment: TutorMoment, advice: PlanAdvice): String {
        val first = moment.best.san.first()
        val square = advice.square.name
        val piece = pieceName(moment.bestMove.from, moment.before)
        val threat = threatText(moment)?.let { " ($it)" }.orEmpty()
        val idea = when (advice.plan) {
            Plan.DEFEND_THREAT -> "$first deals with your opponent's threat$threat before anything else."

            Plan.RECAPTURE ->
                "$first takes back the piece your opponent just captured on $square. " +
                    "After a capture, look at recaptures first."

            Plan.WIN_PAWN -> "$first wins a pawn: the main line ends a pawn up. One extra pawn is often enough to win the endgame."

            Plan.CASTLE -> "$first gets your king to safety and brings a rook towards the centre."

            Plan.KING_ACTIVITY -> "$first brings your king to $square. With few pieces left, the king is a fighting piece."

            Plan.PASSED_PAWN -> "$first pushes your passed pawn to $square. No pawn can stop it, so it ties your opponent down."

            Plan.TRADE_WHEN_AHEAD -> "$first trades a piece. You are ahead in material, so each trade brings a won endgame closer."

            Plan.OUTPOST -> "$first puts your $piece on $square, an outpost: a pawn protects it and no enemy pawn can chase it away."

            Plan.OPEN_FILE -> "$first puts your $piece on the ${square.first()}-file, where none of your pawns block it."

            Plan.DEVELOP -> "$first develops your $piece to $square. In the opening, each move should bring a new piece into play."

            Plan.CENTER -> "$first claims the centre with a pawn on $square, giving your pieces more room."

            Plan.ACTIVATE_PIECE ->
                "$first moves your $piece to $square, where it controls ${advice.mobilityAfter} squares instead of ${advice.mobilityBefore}."
        }
        return "$idea The main line runs ${Wording.line(moment.best)}."
    }

    /** "a fork with Nc7+", or null when no threat is known. */
    fun threatText(moment: TutorMoment): String? {
        val threat = moment.threat ?: return null
        val line = moment.threatLine ?: return null
        val moves = Wording.movesUpTo(line, threat.moveIndex)
        if (threat.motif == Motif.WINS_MATERIAL) return "to win material with $moves"
        val name = PatternGuide.of(threat.motif).name.lowercase()
        return "${article(name)} $name with $moves"
    }

    private fun article(word: String): String = if (word.first() in "aeiou") "an" else "a"
}
