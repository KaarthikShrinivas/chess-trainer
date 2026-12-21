package com.chesstrainer.tutor

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.notation.San
import com.chesstrainer.core.position.Fen
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.engine.SearchLimit
import com.chesstrainer.review.GameReview
import com.chesstrainer.review.MoveReview

/**
 * One moment the tutor walks through.
 *
 * @property review the played move and its verdict.
 * @property before the position the player faced.
 * @property best the engine's line from [before], best move first.
 * @property missed the pattern in [best]: what the player could have done.
 * @property reply the opponent's best line after the played move.
 * @property punished the pattern in [reply], when the played move allowed a tactic; null otherwise.
 * @property threatLine what the opponent would play if it were their move in [before]; null when unknown.
 * @property threat the tactic in [threatLine]: what the opponent was threatening; null when nothing.
 * @property plan the strategic idea behind a quiet best move; null when [missed] is a tactic or no plan fits.
 * @property opponentLast the opponent's move that led to [before]; null at the start of the game.
 * @property bestScore the engine's score of [best], from the player's side; null when unknown.
 */
data class TutorMoment(
    val review: MoveReview,
    val before: Position,
    val best: EngineLineSan,
    val missed: MotifHit,
    val reply: EngineLineSan,
    val punished: MotifHit?,
    val threatLine: EngineLineSan? = null,
    val threat: MotifHit? = null,
    val plan: PlanAdvice? = null,
    val opponentLast: LastMove? = null,
    val bestScore: EngineScore? = null,
) {
    val bestMove: Move get() = best.moves.first()
}

/** A single played move with its SAN and the position it was played from. */
data class LastMove(val move: Move, val san: String, val before: Position)

/** A line of moves with its SAN, starting from [start]. */
data class EngineLineSan(val start: Position, val moves: List<Move>, val san: List<String>) {
    companion object {
        /** Builds the SAN for [moves], cutting the line at the first illegal move. */
        fun of(start: Position, moves: List<Move>): EngineLineSan {
            val legal = mutableListOf<Move>()
            val san = mutableListOf<String>()
            var position = start
            for (move in moves) {
                if (!position.isLegal(move)) break
                san += San.write(position, move)
                legal += move
                position = position.play(move)
            }
            return EngineLineSan(start, legal, san)
        }
    }
}

/** Finds the key moments of a reviewed game and asks the engine for the lines that explain them. */
class TutorAnalyzer(private val engine: ChessEngine, private val limit: SearchLimit = DEFAULT_LIMIT) {

    /** Searches and builds in one go. */
    suspend fun analyse(
        game: Game,
        review: GameReview,
        userColor: Color,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): List<TutorMoment> = TutorBuilder.build(
        game,
        review,
        searchLines(game, review, userColor, onProgress = onProgress),
    )

    /**
     * The engine work only: three searches per key moment (best line, opponent's reply, opponent's threat).
     * This is what gets saved; [TutorBuilder] turns it into moments.
     *
     * @param resumeFrom moments already searched in an earlier, interrupted run; they are kept.
     * @param onCheckpoint gets the moments so far after each new one, to save for resuming.
     * @param onProgress called with (done, total) after each moment.
     */
    suspend fun searchLines(
        game: Game,
        review: GameReview,
        userColor: Color,
        resumeFrom: List<MomentLines> = emptyList(),
        onCheckpoint: (List<MomentLines>) -> Unit = {},
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): List<MomentLines> {
        val picked = KeyMoments.pick(review, userColor)
        val earlier = resumeFrom.associateBy { it.ply }
        val lines = mutableListOf<MomentLines>()
        engine.newGame()
        picked.forEachIndexed { index, move ->
            val known = earlier[move.ply]
            lines += known ?: searchMoment(game, move)
            if (known == null) onCheckpoint(lines.toList())
            onProgress(index + 1, picked.size)
        }
        return lines
    }

    private suspend fun searchMoment(game: Game, move: MoveReview): MomentLines {
        val before = game.positionAt(move.ply - 1)
        val threatPosition = ThreatProbe.positionFor(before)
        return MomentLines(
            ply = move.ply,
            best = search(before),
            reply = search(before.play(move.move)),
            threat = threatPosition?.let { search(it) } ?: ScoredLine.NONE,
        )
    }

    /** The engine's main line and score; [ScoredLine.NONE] when the game is over there. */
    private suspend fun search(position: Position): ScoredLine {
        if (position.legalMoves().isEmpty()) return ScoredLine.NONE
        val top = engine.search(position, limit).lines.firstOrNull() ?: return ScoredLine.NONE
        return ScoredLine(top.moves.take(MAX_LINE_PLIES), top.score)
    }

    companion object {
        /** Deep enough to see short tactics, quick enough for three moments in a few seconds each. */
        val DEFAULT_LIMIT = SearchLimit(depth = 18, moveTimeMs = 1500)

        /** Longest line shown and checked for patterns. */
        const val MAX_LINE_PLIES = 10
    }
}

/** Asks "what would the opponent do if it were their move?": the classic way to spot a threat. */
object ThreatProbe {
    private const val SIDE_FIELD = 1
    private const val EN_PASSANT_FIELD = 3

    /** [position] with the other side to move; null when the side to move is in check (no "pass" exists). */
    fun positionFor(position: Position): Position? {
        if (position.isInCheck()) return null
        val fields = position.toFen().split(' ').toMutableList()
        fields[SIDE_FIELD] = if (position.sideToMove == Color.WHITE) "b" else "w"
        fields[EN_PASSANT_FIELD] = "-"
        return runCatching { Fen.parse(fields.joinToString(" ")) }.getOrNull()
    }
}

/** Rebuilds [TutorMoment]s from saved engine lines: patterns, threats and plans are found here. */
object TutorBuilder {

    /** Moments in game order; a moment is dropped when no better move can be shown. */
    fun build(game: Game, review: GameReview, lines: List<MomentLines>): List<TutorMoment> =
        lines.mapNotNull { line -> review.moves.getOrNull(line.ply - 1)?.let { moment(game, it, line) } }

    private fun moment(game: Game, move: MoveReview, lines: MomentLines): TutorMoment? {
        val before = game.positionAt(move.ply - 1)
        if (!before.isLegal(move.move)) return null
        val best = EngineLineSan.of(before, lines.best.moves.ifEmpty { listOfNotNull(move.bestMove) })
            .takeIf { it.moves.isNotEmpty() } ?: return null
        val after = before.play(move.move)
        val reply = EngineLineSan.of(after, lines.reply.moves)
        val exchange = Exchange.at(game, move.ply - 1)
        val missed = MotifFinder.find(before, best.moves, lines.best.score, exchange.baseline(move.color))
        val threatLine = threatLine(before, lines.threat)
        val threat = threatLine?.let { MotifFinder.find(it.start, it.moves, lines.threat.score) }?.takeIf {
            it.motif.isTactical
        }
        val moment = TutorMoment(
            review = move,
            before = before,
            best = best,
            missed = missed,
            reply = reply,
            punished = tactic(reply, lines.reply, Exchange.at(game, move.ply).baseline(move.color.opposite)),
            threatLine = threatLine,
            threat = threat,
            opponentLast = lastMove(game, move.ply - 1),
            bestScore = lines.best.score,
        )
        if (missed.motif.isTactical) return moment
        // A threat the played move already dealt with is not the lesson.
        val openThreat = threat?.takeIf { moment.threatWasIgnored() }
        return moment.copy(plan = PlanFinder.find(before, best.moves, PlanContext(move.move, openThreat, exchange)))
    }

    /** The move that reached position [index] of the game; null for the start position. */
    private fun lastMove(game: Game, index: Int): LastMove? {
        val move = game.moves.getOrNull(index - 1) ?: return null
        val from = game.positionAt(index - 1)
        if (!from.isLegal(move)) return null
        return LastMove(move, San.write(from, move), from)
    }

    private fun threatLine(before: Position, threat: ScoredLine): EngineLineSan? {
        val start = ThreatProbe.positionFor(before) ?: return null
        return EngineLineSan.of(start, threat.moves).takeIf { it.moves.isNotEmpty() }
    }

    private fun tactic(line: EngineLineSan, scored: ScoredLine, baseline: Int): MotifHit? {
        if (line.moves.isEmpty()) return null
        return MotifFinder.find(line.start, line.moves, scored.score, baseline).takeIf { it.motif.isTactical }
    }
}
