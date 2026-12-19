"""Verify lesson spec with Stockfish: legality, accepted moves, near-equal alternatives, goals."""
import os
import sys
import chess
import chess.engine
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from spec import LESSONS

SF = os.environ.get("STOCKFISH", "stockfish")
MARGIN = 60  # accepted moves must be within this many cp of best (or mate)


def cp(score):
    return score.score(mate_score=100000)


def check_find(eng, board, solution):
    problems = []
    for accepted, reply in solution:
        moves = [chess.Move.from_uci(u) for u in accepted.split("|")]
        for m in moves:
            if m not in board.legal_moves:
                return [f"illegal {m} in {board.fen()}"]
        infos = eng.analyse(board, chess.engine.Limit(depth=20), multipv=10)
        scores = {i["pv"][0]: cp(i["score"].pov(board.turn)) for i in infos}
        best = max(scores.values())
        for m in moves:
            s = scores.get(m)
            if s is None or best - s > MARGIN and best < 90000:
                problems.append(f"accepted {board.san(m)} score {s} best {best}")
        others = [f"{board.san(m)}({s})" for m, s in scores.items() if m not in moves and best - s <= 30]
        if others:
            problems.append(f"near-best not accepted at {board.fen()}: {others} (best {best})")
        board.push(moves[0])
        if reply:
            r = chess.Move.from_uci(reply)
            if r not in board.legal_moves:
                return problems + [f"illegal reply {reply}"]
            board.push(r)
    return problems


def check_play(eng, board, goal):
    info = eng.analyse(board, chess.engine.Limit(depth=22))
    s = info["score"].pov(board.turn)
    kind, n = goal
    if kind in ("checkmate", "promote") and cp(s) < 400:
        return [f"{kind} start not winning: {s}"]
    if kind == "hold" and abs(cp(s)) > 100:
        return [f"hold start not drawn: {s}"]
    return [f"ok ({s})"]


with chess.engine.SimpleEngine.popen_uci(SF) as eng:
    eng.configure({"Threads": 4, "Hash": 256})
    for lesson in LESSONS:
        for i, step in enumerate(lesson["steps"]):
            kind, fen = step[0], step[1]
            board = chess.Board(fen)
            tag = f"{lesson['id']}#{i} {kind}"
            if not board.is_valid():
                print(tag, "INVALID", board.status()); continue
            if kind == "explain":
                bad = [a for a in step[3] if not (0 <= chess.parse_square(a[:2]) < 64)]
                print(tag, "ok" if not bad else bad)
            elif kind == "find":
                print(tag, check_find(eng, board, step[4]) or "ok")
            else:
                print(tag, check_play(eng, board, step[4]))
