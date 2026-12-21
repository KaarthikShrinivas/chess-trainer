package com.chesstrainer.tutor

/**
 * The chess theory behind a pattern or plan, as a coach would teach it.
 *
 * @property principle what the idea is and the rule behind it.
 * @property whyItWorks the reason it succeeds, so it can be found in new positions.
 * @property whenToLook the conditions on the board that make it likely.
 * @property commonMistake how players usually go wrong with it.
 */
data class TheoryCard(val principle: String, val whyItWorks: String, val whenToLook: String, val commonMistake: String)

/** Theory for every [PatternGuide], by guide id. All text is the app's own. */
object TheoryLibrary {

    /** The theory for [guide]; the general "improve your position" theory for an unknown id. */
    fun of(guide: PatternGuide): TheoryCard = CARDS[guide.id] ?: CARDS.getValue(GENERAL)

    /** Ids with theory; every guide id should be here. */
    val ids: Set<String> get() = CARDS.keys

    private const val GENERAL = "positional"

    private val CARDS: Map<String, TheoryCard> = TacticsTheory.CARDS + PlanTheory.CARDS
}

/** Theory for tactical patterns. */
private object TacticsTheory {
    val CARDS = mapOf(
        "fork" to TheoryCard(
            principle = "A fork is one move that creates two threats. Your opponent has one move to answer, " +
                "so they can only deal with one threat, and you collect the other.",
            whyItWorks = "Chess is played one move at a time. Two threats need two answers, unless one move happens " +
                "to cover both. Knights fork best because nothing can block them and they attack pieces of any " +
                "value; a check that also attacks something is the strongest fork, because the check must be answered first.",
            whenToLook =
            "Enemy pieces a knight's jump apart, a king and queen on the same colour of square, or pieces " +
                "with no defender. Look for a square that touches two of them, then check whether you can safely land there.",
            commonMistake =
            "Forking two pieces that are both defended, or landing on a square where the forking piece " +
                "is simply taken. Count what you actually win at the end of the line.",
        ),
        "pin" to TheoryCard(
            principle =
            "A pin attacks a piece that cannot move away without exposing a more valuable piece behind it. " +
                "Against the king the pin is absolute: the piece is not allowed to move at all.",
            whyItWorks =
            "A pinned piece is half a piece: it no longer defends what it seemed to defend and cannot run. " +
                "Pile up on it, with a pawn if you can, and it falls, because it cannot step out of the way.",
            whenToLook = "Two enemy pieces on one line or diagonal with the more valuable one behind, especially the " +
                "king or queen. Knights in front of a king or queen on the same diagonal are classic targets.",
            commonMistake = "Pinning a piece and then letting it go: the opponent breaks the pin with a tempo move. " +
                "Add pressure on the pinned piece at once.",
        ),
        "skewer" to TheoryCard(
            principle = "A skewer is a pin in reverse: you attack the valuable piece in front, it has to move, " +
                "and you take the piece behind it.",
            whyItWorks = "The front piece is worth more than whatever you attack it with, so it must step aside. " +
                "When the front piece is the king, it has no choice at all.",
            whenToLook = "A king or queen standing on the same line as another piece, often in endgames where the " +
                "king comes out and rooks and bishops have open lines.",
            commonMistake = "Skewering when the back piece is defended, so you only trade. Check what is left " +
                "after the capture on the back square.",
        ),
        "discovered-attack" to TheoryCard(
            principle = "A discovered attack moves one piece out of the way of another, so the piece behind attacks " +
                "and the piece that moved makes a threat of its own.",
            whyItWorks =
            "It is a fork made by two pieces. The moving piece can go almost anywhere, even into danger, " +
                "because the opponent has to deal with the uncovered attack first. A discovered check is the strongest form.",
            whenToLook = "Your bishop, rook or queen aimed at the enemy king or queen with one of your own pieces in between.",
            commonMistake = "Moving the blocker to a quiet square. Make the moving piece capture, check or threaten something.",
        ),
        "free-piece" to TheoryCard(
            principle =
            "A piece is loose when it is attacked more times than it is defended, or attacked by a cheaper piece. " +
                "Loose pieces drop off: most games below master level are decided by them.",
            whyItWorks =
            "Every capture is an exchange. If you have more attackers than they have defenders, the last " +
                "capture is yours; if a pawn attacks a knight, the knight is lost even if it is defended.",
            whenToLook = "After every move, ask what changed: which piece just moved away from a defensive job, and " +
                "which pieces are attacked now. Count attackers and defenders on each one.",
            commonMistake = "Not counting to the end. Two attackers against two defenders wins nothing; three against two wins.",
        ),
        "back-rank-mate" to TheoryCard(
            principle = "A king behind an unmoved row of its own pawns has no escape square. A rook or queen on the " +
                "back rank then mates, and the king's own pawns build the box.",
            whyItWorks = "The king is trapped by its own army: no flight square and nothing able to block. Defenders " +
                "that guard the back rank are overloaded, so a sacrifice on that rank often deflects the last one.",
            whenToLook = "Castled king with pawns on f, g and h still at home, and the back rank guarded by only one piece.",
            commonMistake = "Ignoring it for your own king. One pawn move (h3 or h6) in a quiet moment gives your king luft.",
        ),
        "mate" to TheoryCard(
            principle = "A mating attack is a chain of forcing moves (checks first) that leaves the king no escape.",
            whyItWorks =
            "Checks give the opponent the fewest replies, so you can calculate them to the end. A king with " +
                "few defenders and few escape squares cannot survive several attackers.",
            whenToLook =
            "More of your pieces near the enemy king than their defenders, an exposed king, or checks that " +
                "come with tempo. Look at every check, including sacrifices.",
            commonMistake = "Attacking with too few pieces. Bring one more attacker before the final checks.",
        ),
        "promotion" to TheoryCard(
            principle =
            "A passed pawn that reaches the last rank becomes a queen. Close to promotion, a pawn is worth " +
                "as much as a piece.",
            whyItWorks =
            "The defender has to give up a piece, or the whole position, to stop it. Deflecting the one blocker " +
                "is often worth a sacrifice.",
            whenToLook =
            "Passed pawns on the sixth or seventh rank, a defending king that is too far away, or a single " +
                "piece guarding the promotion square.",
            commonMistake = "Pushing too early without support, or forgetting to count king moves: use the square rule.",
        ),
        "wins-material" to TheoryCard(
            principle =
            "Winning material means ending a forcing sequence with more than you started with. Material is " +
                "the most lasting advantage: a clean extra piece usually wins.",
            whyItWorks =
            "Forcing moves (checks, captures, threats) limit replies, so the line can be calculated. If every " +
                "reply still loses something, the material is really won.",
            whenToLook = "Pieces defended only once, pieces on the same line as the king, overloaded defenders doing two jobs.",
            commonMistake = "Stopping the count too early. Play the exchange out to the last capture before deciding.",
        ),
        "positional" to TheoryCard(
            principle = "When there is no tactic, play improves your worst piece, limits your opponent's best one, " +
                "and makes sure your king is safe.",
            whyItWorks = "Small advantages add up: more active pieces mean more threats later, and tactics come " +
                "from the better position.",
            whenToLook = "Quiet positions with no checks or captures that work for either side.",
            commonMistake = "Making a random pawn move. Pawns cannot go back, and each move leaves squares behind it weaker.",
        ),
    )
}

/** Theory for strategic plans. */
private object PlanTheory {
    val CARDS = mapOf(
        "plan-defend-threat" to TheoryCard(
            principle = "Every opponent move has a purpose. Before looking for your own idea, ask what their last move threatens.",
            whyItWorks =
            "Most lost games are lost to one threat that was not seen. Spending a move to stop it keeps your " +
                "position; the best defence also improves a piece.",
            whenToLook = "After every move that attacks, lines up on your king or brings a new piece closer.",
            commonMistake = "Playing your own plan and hoping the threat is not real. Check it like a tactic.",
        ),
        "plan-recapture" to TheoryCard(
            principle = "In an exchange, take back first. Material is counted at the end of the trade, not in the middle.",
            whyItWorks = "A piece captured and not recaptured is simply lost; an 'in-between move' only works if it is forcing.",
            whenToLook = "Every time your opponent captures. Check if a recapture exists before anything else.",
            commonMistake = "Playing an in-between move that is not a check or a bigger threat, and losing the recapture.",
        ),
        "plan-win-pawn" to TheoryCard(
            principle = "A pawn is a small but lasting advantage. In the endgame one extra pawn often decides the game.",
            whyItWorks = "Pawns become queens. Each trade after winning a pawn makes the extra pawn count for more.",
            whenToLook = "Pawns attacked more times than defended, pawns that cannot be defended by another pawn, " +
                "and backward pawns on open files.",
            commonMistake = "Grabbing a pawn that opens lines to your own king or costs several moves of development.",
        ),
        "plan-castle" to TheoryCard(
            principle = "Castle early: it puts the king behind pawns and brings a rook towards the centre in one move.",
            whyItWorks =
            "The centre opens in most openings. A king in the middle faces open files and diagonals; once " +
                "castled it is safe and the rooks connect.",
            whenToLook = "When your minor pieces have moved off the back rank and the centre is opening.",
            commonMistake = "Delaying castling to win a pawn or chase a piece, and getting caught in the centre.",
        ),
        "plan-king-activity" to TheoryCard(
            principle = "In the endgame the king is a strong attacking piece. Bring it to the centre.",
            whyItWorks =
            "With queens and most pieces gone, mate is no longer a danger, and the king can defend pawns, " +
                "attack weak ones and escort passed pawns.",
            whenToLook = "Queens are off and only a few pieces are left.",
            commonMistake = "Leaving the king on its castled square while the opponent's king walks in.",
        ),
        "plan-passed-pawn" to TheoryCard(
            principle =
            "Passed pawns must be pushed. A pawn that no enemy pawn can stop forces the opponent's pieces " +
                "to watch it.",
            whyItWorks = "The further it advances, the more it costs to stop: pieces tied to blocking it are missing elsewhere.",
            whenToLook = "A pawn with no enemy pawns in front of it or on the files beside it, especially when it is supported.",
            commonMistake = "Letting the pawn be blockaded by a knight. Push it before the blocker arrives.",
        ),
        "plan-trade-when-ahead" to TheoryCard(
            principle = "When ahead in material, trade pieces, not pawns.",
            whyItWorks =
            "An extra piece against fewer defenders is decisive; in a simple endgame the extra material is easy " +
                "to convert and the opponent has fewer tricks.",
            whenToLook = "Whenever you are a piece or more ahead and a trade of equal pieces is offered.",
            commonMistake = "Keeping pieces on to 'attack' and giving the opponent chances for counterplay.",
        ),
        "plan-outpost" to TheoryCard(
            principle = "An outpost is a square in the opponent's half that your pawn guards and no enemy pawn can ever attack.",
            whyItWorks =
            "A knight there cannot be chased away and hits squares deep in the enemy camp. The opponent must " +
                "trade a piece for it, often a good bishop.",
            whenToLook = "Holes in front of enemy pawns that have advanced past them, such as d5 after ...e5 and ...c6 are gone.",
            commonMistake = "Putting the piece there before the square is really safe from pawns.",
        ),
        "plan-open-file" to TheoryCard(
            principle = "Rooks belong on open files, where no pawn blocks them.",
            whyItWorks =
            "From an open file a rook can reach the seventh rank, where it attacks pawns from behind and " +
                "traps the king.",
            whenToLook = "A file with no pawns, or none of yours, after pawn trades in the centre.",
            commonMistake = "Leaving rooks on closed files behind their own pawns.",
        ),
        "plan-develop" to TheoryCard(
            principle = "In the opening, bring a new piece into play with almost every move: knights and bishops first, then castle.",
            whyItWorks =
            "The side with more pieces in play wins the fights in the centre. Moving one piece twice gives " +
                "the opponent a free move.",
            whenToLook = "The first ten moves, whenever you still have knights or bishops on their starting squares.",
            commonMistake = "Early queen moves and pawn grabs that cost time.",
        ),
        "plan-center" to TheoryCard(
            principle = "Control the centre (d4, e4, d5, e5) with pawns and pieces.",
            whyItWorks = "Pieces in the centre reach both sides of the board; central pawns take space and push enemy pieces back.",
            whenToLook = "The opening and early middlegame, when a central pawn move is safe.",
            commonMistake = "Pushing central pawns without support, so they become targets.",
        ),
        "plan-activate-piece" to TheoryCard(
            principle = "Improve your worst piece. A piece with few squares does little; move it to where it does more.",
            whyItWorks = "A game is won by the side whose pieces work together. Your weakest piece decides how strong your position is.",
            whenToLook = "In quiet positions: count how many squares each of your pieces controls and find the lowest.",
            commonMistake = "Moving an already good piece again while a bad one stays at home.",
        ),
    )
}
