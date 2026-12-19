package com.chesstrainer.lessons.content

import com.chesstrainer.lessons.Lesson
import com.chesstrainer.lessons.LessonLevel
import com.chesstrainer.lessons.PlayGoal
import com.chesstrainer.lessons.lesson

/** Intermediate lessons: tactics and king and pawn endings. Every position was checked with Stockfish 19 at depth 20. */
internal val intermediateLessons: List<Lesson> = listOf(
    lesson(
        id = "forks",
        level = LessonLevel.INTERMEDIATE,
        title = "Forks",
        summary = "Attack two things at once.",
    ) {
        explain(
            fen = "r3k3/pp6/8/1N6/8/8/PP6/4K3 w - - 0 1",
            text = "A fork attacks two pieces with one move. Knights are the best forkers: look for squares that hit the king and a loose piece together.",
            arrows = listOf("b5c7"),
        )
        findMove(
            fen = "r3k3/pp6/8/1N6/8/8/PP6/4K3 w - - 0 1",
            text = "Win the rook.",
            hint = "Which square attacks both e8 and a8?",
            solution = listOf("b5c7" to null),
            success = "Nc7+ forks king and rook. After the king moves, Nxa8.",
        )
        findMove(
            fen = "r5k1/6pp/8/8/8/8/5PPP/3Q2K1 w - - 0 1",
            text = "The queen forks too. Win the rook.",
            hint = "Check the king along a diagonal that also hits a8.",
            solution = listOf("d1d5" to null),
            success = "Qd5+ checks the king and attacks a8 at the same time.",
        )
        findMove(
            fen = "4k3/pp3ppp/2n1r3/8/3P4/8/PP3PPP/5RK1 w - - 0 1",
            text = "Even pawns fork. You are a piece down: win it back.",
            hint = "Push a pawn between two black pieces.",
            solution = listOf("d4d5" to null),
            success = "d5 attacks the knight and the rook; one of them falls.",
        )
    },
    lesson(
        id = "pins-skewers",
        level = LessonLevel.INTERMEDIATE,
        title = "Pins and skewers",
        summary = "Line up pieces against the king.",
    ) {
        explain(
            fen = "4k3/pp6/2q5/1B6/P7/1P6/5Q2/4K3 b - - 0 1",
            text = "A pin attacks a piece that cannot move without exposing a more valuable piece behind it. Here the queen on c6 cannot leave the line to the king.",
            arrows = listOf("b5e8"),
        )
        findMove(
            fen = "4k3/pp6/2q5/8/P7/1P6/5Q2/4KB2 w - - 0 1",
            text = "Pin the black queen.",
            hint = "Put a defended bishop on the line between queen and king.",
            solution = listOf("f1b5" to null),
            success = "Bb5 pins the queen to the king. It is defended by the a4 pawn, so Black loses the queen for a bishop.",
        )
        explain(
            fen = "3q4/8/8/3k4/8/8/8/3RK3 b - - 0 1",
            text = "A skewer is a pin in reverse: the more valuable piece is in front. When it steps aside, you take what was behind it.",
            arrows = listOf("d1d8"),
        )
        findMove(
            fen = "3q4/8/8/3k4/8/8/8/R3K3 w - - 0 1",
            text = "Skewer the king and win the queen.",
            hint = "Check along the file the king and queen share.",
            solution = listOf("a1d1" to null),
            success = "Rd1+ forces the king off the d-file, then Rxd8.",
        )
    },
    lesson(
        id = "discovered-attacks",
        level = LessonLevel.INTERMEDIATE,
        title = "Discovered attacks",
        summary = "Move one piece to unleash another.",
    ) {
        explain(
            fen = "1q2k3/p4ppp/8/4N3/8/7P/PP3PP1/4R1K1 w - - 0 1",
            text = "Your rook on e1 is aimed at the king, but your own knight blocks it. Moving the knight gives a discovered check, and the knight is free to attack anything.",
            arrows = listOf("e1e8"),
        )
        findMove(
            fen = "1q2k3/p4ppp/8/4N3/8/7P/PP3PP1/4R1K1 w - - 0 1",
            text = "Win the queen with a discovered check.",
            hint = "Move the knight to a square that attacks b8.",
            solution = listOf("e5c6" to null),
            success = "Nc6+ uncovers the rook's check and hits the queen. Black must answer the check, then Nxb8.",
        )
    },
    lesson(
        id = "opposition",
        level = LessonLevel.INTERMEDIATE,
        title = "King and pawn: the opposition",
        summary = "The key to winning king and pawn endings.",
    ) {
        explain(
            fen = "3k4/8/3K4/3P4/8/8/8/8 b - - 0 1",
            text = "Kings face each other with one square between them. The side that must move gives way. Here Black is to move, so White has the opposition and the pawn will promote.",
        )
        findMove(
            fen = "3k4/8/8/3K4/3P4/8/8/8 w - - 0 1",
            text = "Take the opposition.",
            hint = "Step in front of your pawn, facing the black king.",
            solution = listOf("d5d6|d5c6|d5e6" to null),
            success = "Correct. With your king on the 6th rank in front of the pawn, the win is certain.",
        )
        playOut(
            fen = "3k4/8/8/3K4/3P4/8/8/8 w - - 0 1",
            text = "Now promote the pawn against the engine. You have 15 moves.",
            hint = "Lead with the king and use the opposition. Watch out for stalemate.",
            goal = PlayGoal.Promote(maxUserMoves = 15),
        )
    },
)
