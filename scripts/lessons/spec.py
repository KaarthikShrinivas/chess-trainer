"""Lesson content spec: single source for verification and Kotlin generation.

Step kinds:
  ("explain", fen, text, arrows)          arrows: list of uci
  ("find", fen, text, hint, solution, success)
        solution: list of (accepted "a|b", reply or None)
  ("play", fen, text, hint, goal)         goal: ("checkmate", n) | ("promote", n) | ("hold", n)
"""

LESSONS = [
    # ---------------------------------------------------------------- BEGINNER
    dict(id="hanging-pieces", level="BEGINNER", title="Win free pieces",
         summary="Spot pieces nobody defends, and keep yours safe.",
         steps=[
             ("explain", "7k/8/8/8/8/8/PNBRQ3/4K3 w - - 0 1",
              "Pieces have rough values: pawn 1, knight 3, bishop 3, rook 5, queen 9. "
              "Before every move, ask two questions: what does my opponent's last move attack, "
              "and is any piece left undefended?", []),
             ("find", "rnb1kbnr/pppp1ppp/8/4p1q1/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3",
              "Black's queen came out early. Win it.",
              "Which of your pieces attacks g5?",
              [("f3g5", None)],
              "Nxg5 wins the queen for nothing. Nothing on Black's side defends g5."),
             ("find", "rnbqkbnr/ppp2pp1/3p3p/4p1N1/2B1P3/8/PPPP1PPP/RNBQK2R b KQkq - 1 4",
              "You are Black. White's knight jumped to g5. Is it safe there?",
              "Count the attackers and defenders of g5.",
              [("h6g5|d8g5", None)],
              "The knight had no defender, so it was simply lost."),
             ("find", "r1bqk2r/pppp1pp1/2n2n1p/2b1p1B1/2B1P3/3P1N2/PPP2PPP/RN1QK2R w KQkq - 0 6",
              "Black's pawn attacks your bishop. Save it.",
              "Move the bishop to a safe square, or trade it for the knight.",
              [("g5h4|g5e3|g5d2|g5f6|g5c1", None)],
              "Good. When a cheaper piece attacks a more valuable one, move it or trade it at once."),
         ]),
    dict(id="back-rank", level="BEGINNER", title="Back-rank mate",
         summary="Use a king trapped behind its own pawns.",
         steps=[
             ("explain", "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
              "Black's king is boxed in by its own pawns on f7, g7 and h7. "
              "A rook or queen on the back rank gives checkmate.", ["d1d8"]),
             ("find", "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
              "Give checkmate in one move.",
              "The king has no squares on the 7th rank.",
              [("d1d8", None)],
              "Rd8 is checkmate."),
             ("find", "1r4k1/5ppp/8/8/8/8/5PPP/1Q2R1K1 w - - 0 1",
              "Black's rook guards the back rank, but nobody guards the rook. Mate in one.",
              "Take the defender.",
              [("b1b8", None)],
              "Qxb8 is mate. The only defender of the back rank was undefended."),
             ("explain", "6k1/5pp1/7p/8/8/8/5PPP/3R2K1 w - - 0 1",
              "To avoid this, give your king an escape square when you have time. "
              "A small pawn move such as h6 (or h3 for White) is called 'luft'.", ["g8h7"]),
         ]),
    dict(id="queen-mate", level="BEGINNER", title="Checkmate with king and queen",
         summary="Shrink the box, bring the king, avoid stalemate.",
         steps=[
             ("explain", "8/8/8/3k4/8/8/7Q/4K3 w - - 0 1",
              "Use the queen to fence the enemy king into a shrinking box. "
              "Keep the queen a knight's move away from the king, then walk your own king up to help.", []),
             ("find", "k7/8/1K6/8/8/8/7Q/8 w - - 0 1",
              "Your king covers a7 and b7. Finish it.",
              "Check along the 8th rank.",
              [("h2h8", None)],
              "Qh8 is checkmate."),
             ("explain", "k7/2Q5/8/8/8/8/8/K7 b - - 0 1",
              "Careful: here Black is not in check but has no legal move. That is stalemate, a draw. "
              "Always leave the king a square until your final check.", []),
             ("play", "8/8/8/3k4/8/8/7Q/4K3 w - - 0 1",
              "Now checkmate the engine's king. You have 20 moves.",
              "Box the king in with the queen, then bring your king closer.",
              ("checkmate", 20)),
         ]),
    dict(id="rook-ladder", level="BEGINNER", title="Checkmate with two rooks",
         summary="The ladder: rooks take turns pushing the king back.",
         steps=[
             ("explain", "8/8/3k4/8/8/8/8/R3K2R w - - 0 1",
              "One rook cuts the king off along a rank, the other gives check on the next rank. "
              "They take turns, climbing like a ladder, until the king reaches the edge.", ["h1h5"]),
             ("play", "8/8/3k4/8/8/8/8/R3K2R w - - 0 1",
              "Checkmate the engine's king. You have 15 moves.",
              "If the king attacks a rook, move that rook far away along the same rank.",
              ("checkmate", 15)),
         ]),
    # ---------------------------------------------------------------- INTERMEDIATE
    dict(id="forks", level="INTERMEDIATE", title="Forks",
         summary="Attack two things at once.",
         steps=[
             ("explain", "r3k3/pp6/8/1N6/8/8/PP6/4K3 w - - 0 1",
              "A fork attacks two pieces with one move. Knights are the best forkers: "
              "look for squares that hit the king and a loose piece together.", ["b5c7"]),
             ("find", "r3k3/pp6/8/1N6/8/8/PP6/4K3 w - - 0 1",
              "Win the rook.",
              "Which square attacks both e8 and a8?",
              [("b5c7", None)],
              "Nc7+ forks king and rook. After the king moves, Nxa8."),
             ("find", "r5k1/6pp/8/8/8/8/5PPP/3Q2K1 w - - 0 1",
              "The queen forks too. Win the rook.",
              "Check the king along a diagonal that also hits a8.",
              [("d1d5", None)],
              "Qd5+ checks the king and attacks a8 at the same time."),
             ("find", "4k3/pp3ppp/2n1r3/8/3P4/8/PP3PPP/5RK1 w - - 0 1",
              "Even pawns fork. You are a piece down: win it back.",
              "Push a pawn between two black pieces.",
              [("d4d5", None)],
              "d5 attacks the knight and the rook; one of them falls."),
         ]),
    dict(id="pins-skewers", level="INTERMEDIATE", title="Pins and skewers",
         summary="Line up pieces against the king.",
         steps=[
             ("explain", "4k3/pp6/2q5/1B6/P7/1P6/5Q2/4K3 b - - 0 1",
              "A pin attacks a piece that cannot move without exposing a more valuable piece behind it. "
              "Here the queen on c6 cannot leave the line to the king.", ["b5e8"]),
             ("find", "4k3/pp6/2q5/8/P7/1P6/5Q2/4KB2 w - - 0 1",
              "Pin the black queen.",
              "Put a defended bishop on the line between queen and king.",
              [("f1b5", None)],
              "Bb5 pins the queen to the king. It is defended by the a4 pawn, so Black loses the queen for a bishop."),
             ("explain", "3q4/8/8/3k4/8/8/8/3RK3 b - - 0 1",
              "A skewer is a pin in reverse: the more valuable piece is in front. "
              "When it steps aside, you take what was behind it.", ["d1d8"]),
             ("find", "3q4/8/8/3k4/8/8/8/R3K3 w - - 0 1",
              "Skewer the king and win the queen.",
              "Check along the file the king and queen share.",
              [("a1d1", None)],
              "Rd1+ forces the king off the d-file, then Rxd8."),
         ]),
    dict(id="discovered-attacks", level="INTERMEDIATE", title="Discovered attacks",
         summary="Move one piece to unleash another.",
         steps=[
             ("explain", "1q2k3/p4ppp/8/4N3/8/7P/PP3PP1/4R1K1 w - - 0 1",
              "Your rook on e1 is aimed at the king, but your own knight blocks it. "
              "Moving the knight gives a discovered check, and the knight is free to attack anything.", ["e1e8"]),
             ("find", "1q2k3/p4ppp/8/4N3/8/7P/PP3PP1/4R1K1 w - - 0 1",
              "Win the queen with a discovered check.",
              "Move the knight to a square that attacks b8.",
              [("e5c6", None)],
              "Nc6+ uncovers the rook's check and hits the queen. Black must answer the check, then Nxb8."),
         ]),
    dict(id="opposition", level="INTERMEDIATE", title="King and pawn: the opposition",
         summary="The key to winning king and pawn endings.",
         steps=[
             ("explain", "3k4/8/3K4/3P4/8/8/8/8 b - - 0 1",
              "Kings face each other with one square between them. The side that must move gives way. "
              "Here Black is to move, so White has the opposition and the pawn will promote.", []),
             ("find", "3k4/8/8/3K4/3P4/8/8/8 w - - 0 1",
              "Take the opposition.",
              "Step in front of your pawn, facing the black king.",
              [("d5d6|d5c6|d5e6", None)],
              "Correct. With your king on the 6th rank in front of the pawn, the win is certain."),
             ("play", "3k4/8/8/3K4/3P4/8/8/8 w - - 0 1",
              "Now promote the pawn against the engine. You have 15 moves.",
              "Lead with the king and use the opposition. Watch out for stalemate.",
              ("promote", 15)),
         ]),
    # ---------------------------------------------------------------- ADVANCED
    dict(id="outposts", level="ADVANCED", title="Knight outposts",
         summary="Plant a knight where pawns can never chase it.",
         steps=[
             ("explain", "r4rk1/pp1nbppp/3p4/3Np3/4P3/8/PPP1BPPP/R4RK1 b - - 0 1",
              "d5 is an outpost: your e4 pawn guards it and no black pawn can ever attack it. "
              "A knight there controls the board and is hard to remove.", []),
             ("find", "r4rk1/pp1nbppp/3p4/4p3/4P3/2N5/PPP1BPPP/R4RK1 w - - 0 1",
              "Occupy the outpost.",
              "Black's d6 and e5 pawns can never attack d5.",
              [("c3d5", None)],
              "Nd5 dominates. Black's bishop on e7 is now passive."),
         ]),
    dict(id="greek-gift", level="ADVANCED", title="The Greek gift sacrifice",
         summary="Bxh7+ against the castled king.",
         steps=[
             ("explain", "rnbq1rk1/pppn1ppp/4p3/3pP3/1b1P4/2NB1N2/PPP2PPP/R1BQK2R w KQ - 0 7",
              "Look for three things: a bishop aimed at h7, a knight that can reach g5, "
              "and a queen that can reach h5. With no black knight on f6, h7 is weak.", ["d3h7"]),
             ("find", "rnbq1rk1/pppn1ppp/4p3/3pP3/1b1P4/2NB1N2/PPP2PPP/R1BQK2R w KQ - 0 7",
              "Play the sacrifice and follow it up.",
              "Start with the bishop, then the knight, then the queen.",
              [("d3h7", "g8h7"), ("f3g5", "h7g8"), ("d1h5|d1d3", None)],
              "Mate on h7 can only be stopped by giving up the queen for the knight."),
         ]),
    dict(id="lucena", level="ADVANCED", title="Lucena: building a bridge",
         summary="The winning method in rook and pawn endings.",
         steps=[
             ("explain", "1K6/1P1k4/8/8/8/8/r7/2R5 w - - 0 1",
              "Your king shelters in front of the pawn; your rook cuts the black king off. "
              "To get out, check the king away, then put the rook on the 4th rank to block the checks: the bridge.", ["c1d1", "d1d4"]),
             ("play", "1K6/1P1k4/8/8/8/8/r7/2R5 w - - 0 1",
              "Promote the pawn against the engine. You have 20 moves.",
              "Rd1+ first, then Rd4. Leave the shelter only when the rook can block checks.",
              ("promote", 20)),
         ]),
    dict(id="philidor", level="ADVANCED", title="Philidor: holding the draw",
         summary="Defend rook endings a pawn down.",
         steps=[
             ("explain", "4k3/8/r7/4K3/4P3/8/8/7R b - - 0 1",
              "Keep your rook on the 6th rank so the white king cannot advance. "
              "When the pawn reaches the 6th, drop the rook back and check from behind.", ["a6a1"]),
             ("play", "4k3/8/r7/4K3/4P3/8/8/7R b - - 0 1",
              "You are Black. Hold the draw for 15 moves.",
              "Stay on the 6th rank until the pawn moves there; then check from far away.",
              ("hold", 15)),
         ]),
]
