package com.chesstrainer.lessons.content

import com.chesstrainer.core.model.Color
import com.chesstrainer.lessons.Lesson
import com.chesstrainer.lessons.LessonLevel
import com.chesstrainer.lessons.PlayGoal
import com.chesstrainer.lessons.lesson

/** Advanced lessons: strategy, attack and rook endings. Every position was checked with Stockfish 19 at depth 20. */
internal val advancedLessons: List<Lesson> = listOf(
    lesson(
        id = "outposts",
        level = LessonLevel.ADVANCED,
        title = "Knight outposts",
        summary = "Plant a knight where pawns can never chase it.",
    ) {
        explain(
            fen = "r4rk1/pp1nbppp/3p4/3Np3/4P3/8/PPP1BPPP/R4RK1 b - - 0 1",
            text = "d5 is an outpost: your e4 pawn guards it and no black pawn can ever attack it. A knight there controls the board and is hard to remove.",
        )
        findMove(
            fen = "r4rk1/pp1nbppp/3p4/4p3/4P3/2N5/PPP1BPPP/R4RK1 w - - 0 1",
            text = "Occupy the outpost.",
            hint = "Black's d6 and e5 pawns can never attack d5.",
            solution = listOf("c3d5" to null),
            success = "Nd5 dominates. Black's bishop on e7 is now passive.",
        )
    },
    lesson(
        id = "greek-gift",
        level = LessonLevel.ADVANCED,
        title = "The Greek gift sacrifice",
        summary = "Bxh7+ against the castled king.",
    ) {
        explain(
            fen = "rnbq1rk1/pppn1ppp/4p3/3pP3/1b1P4/2NB1N2/PPP2PPP/R1BQK2R w KQ - 0 7",
            text = "Look for three things: a bishop aimed at h7, a knight that can reach g5, and a queen that can reach h5. With no black knight on f6, h7 is weak.",
            arrows = listOf("d3h7"),
        )
        findMove(
            fen = "rnbq1rk1/pppn1ppp/4p3/3pP3/1b1P4/2NB1N2/PPP2PPP/R1BQK2R w KQ - 0 7",
            text = "Play the sacrifice and follow it up.",
            hint = "Start with the bishop, then the knight, then the queen.",
            solution = listOf("d3h7" to "g8h7", "f3g5" to "h7g8", "d1h5|d1d3" to null),
            success = "Mate on h7 can only be stopped by giving up the queen for the knight.",
        )
    },
    lesson(
        id = "lucena",
        level = LessonLevel.ADVANCED,
        title = "Lucena: building a bridge",
        summary = "The winning method in rook and pawn endings.",
    ) {
        explain(
            fen = "1K6/1P1k4/8/8/8/8/r7/2R5 w - - 0 1",
            text = "Your king shelters in front of the pawn; your rook cuts the black king off. To get out, check the king away, then put the rook on the 4th rank to block the checks: the bridge.",
            arrows = listOf("c1d1", "d1d4"),
        )
        playOut(
            fen = "1K6/1P1k4/8/8/8/8/r7/2R5 w - - 0 1",
            text = "Promote the pawn against the engine. You have 20 moves.",
            hint = "Rd1+ first, then Rd4. Leave the shelter only when the rook can block checks.",
            goal = PlayGoal.Promote(maxUserMoves = 20),
        )
    },
    lesson(
        id = "philidor",
        level = LessonLevel.ADVANCED,
        title = "Philidor: holding the draw",
        summary = "Defend rook endings a pawn down.",
    ) {
        explain(
            fen = "4k3/8/r7/4K3/4P3/8/8/7R b - - 0 1",
            text = "Keep your rook on the 6th rank so the white king cannot advance. When the pawn reaches the 6th, drop the rook back and check from behind.",
            arrows = listOf("a6a1"),
            orientation = Color.BLACK,
        )
        playOut(
            fen = "4k3/8/r7/4K3/4P3/8/8/7R b - - 0 1",
            text = "You are Black. Hold the draw for 15 moves.",
            hint = "Stay on the 6th rank until the pawn moves there; then check from far away.",
            goal = PlayGoal.Hold(maxUserMoves = 15),
        )
    },
)
