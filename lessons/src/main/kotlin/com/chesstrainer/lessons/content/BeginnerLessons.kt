package com.chesstrainer.lessons.content

import com.chesstrainer.lessons.Lesson
import com.chesstrainer.lessons.LessonLevel
import com.chesstrainer.lessons.PlayGoal
import com.chesstrainer.lessons.lesson

/** Beginner lessons: safety, basic mates. Every position was checked with Stockfish 19 at depth 20. */
internal val beginnerLessons: List<Lesson> = listOf(
    lesson(
        id = "hanging-pieces",
        level = LessonLevel.BEGINNER,
        title = "Win free pieces",
        summary = "Spot pieces nobody defends, and keep yours safe.",
    ) {
        explain(
            fen = "7k/8/8/8/8/8/PNBRQ3/4K3 w - - 0 1",
            text = "Pieces have rough values: pawn 1, knight 3, bishop 3, rook 5, queen 9. Before every move, ask two questions: what does my opponent's last move attack, and is any piece left undefended?",
        )
        findMove(
            fen = "rnb1kbnr/pppp1ppp/8/4p1q1/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3",
            text = "Black's queen came out early. Win it.",
            hint = "Which of your pieces attacks g5?",
            solution = listOf("f3g5" to null),
            success = "Nxg5 wins the queen for nothing. Nothing on Black's side defends g5.",
        )
        findMove(
            fen = "rnbqkbnr/ppp2pp1/3p3p/4p1N1/2B1P3/8/PPPP1PPP/RNBQK2R b KQkq - 1 4",
            text = "You are Black. White's knight jumped to g5. Is it safe there?",
            hint = "Count the attackers and defenders of g5.",
            solution = listOf("h6g5|d8g5" to null),
            success = "The knight had no defender, so it was simply lost.",
        )
        findMove(
            fen = "r1bqk2r/pppp1pp1/2n2n1p/2b1p1B1/2B1P3/3P1N2/PPP2PPP/RN1QK2R w KQkq - 0 6",
            text = "Black's pawn attacks your bishop. Save it.",
            hint = "Move the bishop to a safe square, or trade it for the knight.",
            solution = listOf("g5h4|g5e3|g5d2|g5f6|g5c1" to null),
            success = "Good. When a cheaper piece attacks a more valuable one, move it or trade it at once.",
        )
    },
    lesson(
        id = "back-rank",
        level = LessonLevel.BEGINNER,
        title = "Back-rank mate",
        summary = "Use a king trapped behind its own pawns.",
    ) {
        explain(
            fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
            text = "Black's king is boxed in by its own pawns on f7, g7 and h7. A rook or queen on the back rank gives checkmate.",
            arrows = listOf("d1d8"),
        )
        findMove(
            fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
            text = "Give checkmate in one move.",
            hint = "The king has no squares on the 7th rank.",
            solution = listOf("d1d8" to null),
            success = "Rd8 is checkmate.",
        )
        findMove(
            fen = "1r4k1/5ppp/8/8/8/8/5PPP/1Q2R1K1 w - - 0 1",
            text = "Black's rook guards the back rank, but nobody guards the rook. Mate in one.",
            hint = "Take the defender.",
            solution = listOf("b1b8" to null),
            success = "Qxb8 is mate. The only defender of the back rank was undefended.",
        )
        explain(
            fen = "6k1/5pp1/7p/8/8/8/5PPP/3R2K1 w - - 0 1",
            text = "To avoid this, give your king an escape square when you have time. A small pawn move such as h6 (or h3 for White) is called 'luft'.",
            arrows = listOf("g8h7"),
        )
    },
    lesson(
        id = "queen-mate",
        level = LessonLevel.BEGINNER,
        title = "Checkmate with king and queen",
        summary = "Shrink the box, bring the king, avoid stalemate.",
    ) {
        explain(
            fen = "8/8/8/3k4/8/8/7Q/4K3 w - - 0 1",
            text = "Use the queen to fence the enemy king into a shrinking box. Keep the queen a knight's move away from the king, then walk your own king up to help.",
        )
        findMove(
            fen = "k7/8/1K6/8/8/8/7Q/8 w - - 0 1",
            text = "Your king covers a7 and b7. Finish it.",
            hint = "Check along the 8th rank.",
            solution = listOf("h2h8" to null),
            success = "Qh8 is checkmate.",
        )
        explain(
            fen = "k7/2Q5/8/8/8/8/8/K7 b - - 0 1",
            text = "Careful: here Black is not in check but has no legal move. That is stalemate, a draw. Always leave the king a square until your final check.",
        )
        playOut(
            fen = "8/8/8/3k4/8/8/7Q/4K3 w - - 0 1",
            text = "Now checkmate the engine's king. You have 20 moves.",
            hint = "Box the king in with the queen, then bring your king closer.",
            goal = PlayGoal.Checkmate(maxUserMoves = 20),
        )
    },
    lesson(
        id = "rook-ladder",
        level = LessonLevel.BEGINNER,
        title = "Checkmate with two rooks",
        summary = "The ladder: rooks take turns pushing the king back.",
    ) {
        explain(
            fen = "8/8/3k4/8/8/8/8/R3K2R w - - 0 1",
            text = "One rook cuts the king off along a rank, the other gives check on the next rank. They take turns, climbing like a ladder, until the king reaches the edge.",
            arrows = listOf("h1h5"),
        )
        playOut(
            fen = "8/8/3k4/8/8/8/8/R3K2R w - - 0 1",
            text = "Checkmate the engine's king. You have 15 moves.",
            hint = "If the king attacks a rook, move that rook far away along the same rank.",
            goal = PlayGoal.Checkmate(maxUserMoves = 15),
        )
    },
)
