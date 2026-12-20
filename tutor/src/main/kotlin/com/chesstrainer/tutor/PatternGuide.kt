package com.chesstrainer.tutor

/**
 * How to recognise a pattern or plan next time: a name, the idea in one sentence, a short
 * checklist, and the lesson that practises it (an id from the lessons catalogue; null when none fits).
 *
 * @property id stable key, e.g. "fork" or "plan-castle", used to group repeats in the summary.
 */
data class PatternGuide(
    val id: String,
    val name: String,
    val idea: String,
    val howToSpot: List<String>,
    val lessonId: String?,
) {
    /** True for a strategic plan, false for a tactical pattern. */
    val isPlan: Boolean get() = id.startsWith(PLAN_PREFIX)

    companion object {
        internal const val PLAN_PREFIX = "plan-"

        fun of(motif: Motif): PatternGuide = BY_MOTIF.getValue(motif)

        fun of(plan: Plan): PatternGuide = PlanGuides.of(plan)

        private val BY_MOTIF: Map<Motif, PatternGuide> = mapOf(
            Motif.FORK to PatternGuide(
                "fork",
                name = "Fork",
                idea = "One piece attacks two targets at once, and only one of them can be saved.",
                howToSpot = listOf(
                    "Look at every square your knights and queen can reach: does one of them hit two pieces?",
                    "The best targets are the king, the queen and pieces with no defender.",
                    "A check that also attacks a piece is the strongest fork of all.",
                ),
                lessonId = "forks",
            ),

            Motif.PIN to PatternGuide(
                "pin",
                name = "Pin",
                idea = "A piece cannot move without exposing a more valuable piece behind it.",
                howToSpot = listOf(
                    "Look for two enemy pieces on the same line, diagonal, rank or file.",
                    "Put a bishop, rook or queen on that line so the front piece is stuck.",
                    "Then attack the pinned piece again: it cannot run away.",
                ),
                lessonId = "pins-skewers",
            ),

            Motif.SKEWER to PatternGuide(
                "skewer",
                name = "Skewer",
                idea = "A valuable piece is attacked and must move, uncovering a piece behind it.",
                howToSpot = listOf(
                    "Look for a king or queen lined up with another piece behind it.",
                    "Attack the front piece with a bishop, rook or queen, ideally with check.",
                    "When it steps aside, take what was behind it.",
                ),
                lessonId = "pins-skewers",
            ),

            Motif.DISCOVERED_ATTACK to PatternGuide(
                "discovered-attack",
                name = "Discovered attack",
                idea = "Moving one piece opens a line for another, so two attacks land at once.",
                howToSpot = listOf(
                    "Find your own bishops, rooks and queen that are blocked by one of your pieces.",
                    "Ask what that line would hit if the blocker moved away.",
                    "Move the blocker with a threat of its own, ideally a check or capture.",
                ),
                lessonId = "discovered-attacks",
            ),

            Motif.FREE_PIECE to PatternGuide(
                "free-piece",
                name = "Loose piece",
                idea = "A piece without enough defenders can simply be taken.",
                howToSpot = listOf(
                    "After every move, ask what your opponent's last move left unprotected.",
                    "Count attackers and defenders on each piece before you move.",
                    "Before you move, check that your own pieces are still defended.",
                ),
                lessonId = "hanging-pieces",
            ),

            Motif.BACK_RANK_MATE to PatternGuide(
                "back-rank-mate",
                name = "Back-rank mate",
                idea = "A king boxed in by its own pawns is mated by a rook or queen on the back rank.",
                howToSpot = listOf(
                    "Check whether the enemy king has any escape square off the back rank.",
                    "If not, see if a rook or queen can reach that rank, even with a sacrifice.",
                    "For your own king, make an escape square (luft) with a pawn move in time.",
                ),
                lessonId = "back-rank",
            ),

            Motif.MATE to PatternGuide(
                "mate",
                name = "Mating attack",
                idea = "A run of forcing moves leaves the king with no escape.",
                howToSpot = listOf(
                    "Look at every check first, even ones that give up material.",
                    "Count the king's escape squares and which of your pieces cover them.",
                    "Bring one more attacker before checking if the king can still run.",
                ),
                lessonId = null,
            ),

            Motif.PROMOTION to PatternGuide(
                "promotion",
                name = "Promotion",
                idea = "A pawn reaching the last rank becomes a queen and decides the game.",
                howToSpot = listOf(
                    "Track passed pawns: no enemy pawn can stop them.",
                    "Count how many moves the pawn and the defending king each need.",
                    "Clear the path or deflect the blocker, even at the cost of a piece.",
                ),
                lessonId = null,
            ),

            Motif.WINS_MATERIAL to PatternGuide(
                "wins-material",
                name = "Winning material",
                idea = "A forcing sequence of captures and threats ends with you a piece or pawns up.",
                howToSpot = listOf(
                    "Check every capture, check and threat before you choose a quiet move.",
                    "Count the exchange to the end: who is left standing on the square?",
                    "Look for pieces that are defended only once and attack them twice.",
                ),
                lessonId = "hanging-pieces",
            ),

            Motif.POSITIONAL to PatternGuide(
                "positional",
                name = "Improving your position",
                idea = "With no tactic on the board, the best move makes your pieces and pawns work better.",
                howToSpot = listOf(
                    "Find your worst-placed piece and give it a better square.",
                    "Ask what your opponent wants to do next, and stop it.",
                    "Avoid pawn moves that leave holes near your king.",
                ),
                lessonId = null,
            ),
        )
    }
}
