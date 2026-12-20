package com.chesstrainer.tutor

/** "How to spot it" guides for the strategic plans the tutor recognises. All wording is the app's own. */
internal object PlanGuides {

    fun of(plan: Plan): PatternGuide = BY_PLAN.getValue(plan)

    private val BY_PLAN: Map<Plan, PatternGuide> = mapOf(
        Plan.DEFEND_THREAT to PatternGuide(
            "plan-defend-threat",
            name = "Check your opponent's threat",
            idea = "Before your own plans, see what your opponent's last move threatens.",
            howToSpot = listOf(
                "After every opponent move, ask: what does it attack, and what does it allow next?",
                "Look at their checks, captures and attacks as if it were their turn again.",
                "Only when nothing is threatened, go on with your own plan.",
            ),
            lessonId = "hanging-pieces",
        ),
        Plan.RECAPTURE to PatternGuide(
            "plan-recapture",
            name = "Recapture first",
            idea = "When your opponent takes one of your pieces, taking back is usually the first move to look at.",
            howToSpot = listOf(
                "After every capture, ask: can I take back, and with which piece?",
                "Recapture with the piece that leaves your position best (often towards the centre).",
                "Only skip the recapture for something bigger: a check, a mate threat, or a stronger capture.",
            ),
            lessonId = "hanging-pieces",
        ),
        Plan.WIN_PAWN to PatternGuide(
            "plan-win-pawn",
            name = "Win loose pawns",
            idea = "Small gains add up: a pawn won safely is often the whole game in the endgame.",
            howToSpot = listOf(
                "For every enemy pawn, count its attackers and defenders.",
                "Check what the capture allows: can your opponent win it back or attack your king?",
                "Once a pawn up, trade pieces and head for the endgame.",
            ),
            lessonId = "hanging-pieces",
        ),
        Plan.CASTLE to PatternGuide(
            "plan-castle",
            name = "King safety: castle early",
            idea = "A king in the centre is a target; castling tucks it away and brings a rook into play.",
            howToSpot = listOf(
                "Aim to castle within the first ten moves.",
                "If the centre may open (pawns traded on d or e files), castle before it does.",
                "Do not push the pawns in front of your castled king without a reason.",
            ),
            lessonId = null,
        ),
        Plan.KING_ACTIVITY to PatternGuide(
            "plan-king-activity",
            name = "Activate your king",
            idea = "With few pieces left, the king is a strong attacker and defender: bring it to the centre.",
            howToSpot = listOf(
                "Once queens are off and few pieces remain, march the king towards the centre.",
                "Use it to support your passed pawns or stop the opponent's.",
                "In pawn endings, think about the opposition: kings facing each other with one square between.",
            ),
            lessonId = "opposition",
        ),
        Plan.PASSED_PAWN to PatternGuide(
            "plan-passed-pawn",
            name = "Push passed pawns",
            idea = "A pawn with no enemy pawns in front of it on its own or neighbouring files can become a queen.",
            howToSpot = listOf(
                "Look for pawns that no enemy pawn can stop.",
                "Support them with the king or a rook behind them.",
                "Block the opponent's passed pawns with a piece, ideally a knight.",
            ),
            lessonId = null,
        ),
        Plan.TRADE_WHEN_AHEAD to PatternGuide(
            "plan-trade-when-ahead",
            name = "Trade pieces when ahead",
            idea = "When you have more material, every even trade makes your extra material count for more.",
            howToSpot = listOf(
                "Ahead by a piece or more? Offer trades of equal pieces.",
                "Trade pieces, not pawns: keep pawns to make a new queen later.",
                "Behind in material? Avoid trades and keep pieces on for counterplay.",
            ),
            lessonId = null,
        ),
        Plan.OUTPOST to PatternGuide(
            "plan-outpost",
            name = "Use an outpost",
            idea = "A square in the opponent's half, defended by your pawn, where no enemy pawn can chase your piece away.",
            howToSpot = listOf(
                "Look for holes: squares the opponent's pawns can no longer cover.",
                "Put a knight there, defended by a pawn.",
                "A knight on an outpost often beats a bishop.",
            ),
            lessonId = "outposts",
        ),
        Plan.OPEN_FILE to PatternGuide(
            "plan-open-file",
            name = "Rooks on open files",
            idea = "Rooks and queens belong on files with no pawns of your own, where they can reach the opponent's camp.",
            howToSpot = listOf(
                "After a pawn trade, see which files are open or half-open.",
                "Put a rook there first; doubling rooks makes it even stronger.",
                "Aim for the 7th rank: a rook there attacks pawns and hems in the king.",
            ),
            lessonId = null,
        ),
        Plan.DEVELOP to PatternGuide(
            "plan-develop",
            name = "Develop your pieces",
            idea = "In the opening, every move should bring a new piece into play.",
            howToSpot = listOf(
                "Bring out knights and bishops before moving the same piece twice.",
                "Do not bring the queen out early, where it can be chased with tempo.",
                "Count your developed pieces against your opponent's.",
            ),
            lessonId = null,
        ),
        Plan.CENTER to PatternGuide(
            "plan-center",
            name = "Fight for the centre",
            idea = "Pawns on d4, e4, d5 or e5 give your pieces room and take squares away from the opponent.",
            howToSpot = listOf(
                "In the opening, put a pawn or two in the centre.",
                "Support central pawns with pieces instead of rushing them forward.",
                "If your opponent takes the centre, challenge it with your own pawns.",
            ),
            lessonId = null,
        ),
        Plan.ACTIVATE_PIECE to PatternGuide(
            "plan-activate-piece",
            name = "Improve your worst piece",
            idea = "A piece that controls more squares does more work; find the one doing least and give it a better square.",
            howToSpot = listOf(
                "Count the squares each of your pieces controls.",
                "The piece with the fewest is the one to improve.",
                "Open lines for bishops and rooks; bring knights towards the centre.",
            ),
            lessonId = null,
        ),
    )
}
