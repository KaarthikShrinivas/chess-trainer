package com.chesstrainer.tutor

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.movegen.Attacks
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.EngineScore

/**
 * Names the pattern in an engine line by checking the board after each of the mover's moves:
 * mate, fork, discovered attack, pin, skewer, free piece, promotion; otherwise material or a
 * quiet improvement. Tactical patterns only count when the line really wins material or mates,
 * so a "fork" that wins nothing is not reported.
 */
object MotifFinder {

    /**
     * @param start position before the line, with the mover to play.
     * @param line the engine's line, mover's move first. Illegal moves end the line early.
     * @param score the engine's score of [start] from the mover's view; null when unknown.
     * @param baseline the mover's material lead before the exchange in progress began (see [Exchange]);
     *   null to count from [start]. Taking back a piece just lost is not a win of material.
     */
    fun find(start: Position, line: List<Move>, score: EngineScore?, baseline: Int? = null): MotifHit {
        val positions = replay(start, line)
        val played = line.take(positions.size - 1)
        val mover = start.sideToMove
        mateHit(positions, played, score)?.let { return it }

        val gain = materialGain(positions, mover, baseline)
        if (gain >= MIN_TACTICAL_GAIN) {
            tacticalHit(positions, played)?.let { return it.copy(materialGain = gain) }
        }
        return when {
            gain >= MIN_TACTICAL_GAIN -> MotifHit(Motif.WINS_MATERIAL, materialGain = gain)
            played.firstOrNull()?.promotion != null -> MotifHit(Motif.PROMOTION, square = played.first().to)
            else -> MotifHit(Motif.POSITIONAL)
        }
    }

    // ---- Mate ----------------------------------------------------------------------------------

    private fun mateHit(positions: List<Position>, line: List<Move>, score: EngineScore?): MotifHit? {
        val mateIn = (score as? EngineScore.Mate)?.moves?.takeIf { it > 0 } ?: return null
        val final = positions.last()
        val isMateOnBoard = final.legalMoves().isEmpty() && final.isInCheck()
        val motif = if (isMateOnBoard && isBackRankMate(final, line.lastOrNull())) Motif.BACK_RANK_MATE else Motif.MATE
        val king = final.kingSquare(final.sideToMove)
        return MotifHit(
            motif,
            moveIndex = line.lastIndex.coerceAtLeast(0),
            square = line.lastOrNull()?.to,
            targets = listOfNotNull(king),
            mateIn = mateIn,
        )
    }

    /** Mated king on its own back rank, mated by a rook or queen along that rank. */
    private fun isBackRankMate(final: Position, lastMove: Move?): Boolean {
        val loser = final.sideToMove
        val king = final.kingSquare(loser) ?: return false
        val mater = lastMove?.let { final.pieceAt(it.to) } ?: return false
        val backRank = if (loser == Color.WHITE) Square.FIRST_RANK else Square.LAST_RANK
        val heavy = mater.type == PieceType.ROOK || mater.type == PieceType.QUEEN
        return king.rank == backRank && lastMove.to.rank == backRank && heavy
    }

    // ---- Tactics on the mover's moves -----------------------------------------------------------

    private fun tacticalHit(positions: List<Position>, line: List<Move>): MotifHit? {
        val moverMoves = line.indices.filter { it % 2 == 0 }.take(MAX_PATTERN_MOVES)
        for (index in moverMoves) {
            val before = positions[index]
            val after = positions[index + 1]
            val move = line[index]
            // Taking a loose piece outright is the whole story, even if the capturer then hits more.
            val capture = if (index == 0) freePiece(before, after, move) else null
            val hit = capture ?: fork(after, move) ?: discoveredAttack(before, after, move) ?: pinOrSkewer(after, move)
                ?: promotion(move)
            if (hit != null) return hit.copy(moveIndex = index)
        }
        return null
    }

    /** The moved piece attacks two or more pieces worth attacking, and cannot simply be taken. */
    private fun fork(after: Position, move: Move): MotifHit? {
        val piece = after.pieceAt(move.to) ?: return null
        if (BoardVision.isEnPrise(after, move.to)) return null
        val value = BoardVision.valueOf(piece.type)
        val targets = BoardVision.attackedEnemies(after, move.to).filter {
            BoardVision.isWorthAttacking(
                after,
                it,
                value,
            )
        }
        if (targets.size < FORK_TARGETS) return null
        return MotifHit(Motif.FORK, square = move.to, targets = targets.sortedByDescending { after.valueAt(it) })
    }

    /** Moving one piece opens a line for another, which now attacks something worth attacking. */
    private fun discoveredAttack(before: Position, after: Position, move: Move): MotifHit? {
        val mover = after.pieceAt(move.to)?.color ?: return null
        for ((square, piece) in after.pieces(mover)) {
            if (square == move.to || piece.type !in SLIDERS) continue
            val earlier = BoardVision.attackedEnemies(before, square).toSet()
            val value = BoardVision.valueOf(piece.type)
            val fresh = BoardVision.attackedEnemies(after, square)
                .filter { it !in earlier && BoardVision.isWorthAttacking(after, it, value) }
            if (fresh.isNotEmpty()) return MotifHit(Motif.DISCOVERED_ATTACK, square = square, targets = fresh)
        }
        return null
    }

    /** A moved slider attacks a piece with a more valuable one behind it (pin) or a less valuable one (skewer). */
    private fun pinOrSkewer(after: Position, move: Move): MotifHit? {
        val piece = after.pieceAt(move.to) ?: return null
        if (piece.type !in SLIDERS || BoardVision.isEnPrise(after, move.to)) return null
        return BoardVision.attackedEnemies(after, move.to).firstNotNullOfOrNull { front ->
            val back = BoardVision.pieceBehind(after, move.to, front)
                ?.takeIf { after.pieceAt(it)?.color == piece.color.opposite }
            back?.let { lineMotif(after, front, it, BoardVision.valueOf(piece.type)) }
                ?.let { motif -> MotifHit(motif, square = move.to, targets = listOf(front, back)) }
        }
    }

    /** Pin, skewer or nothing, for two enemy pieces lined up behind each other. */
    private fun lineMotif(after: Position, front: Square, back: Square, attackerValue: Int): Motif? {
        val frontValue = after.valueAt(front)
        val backValue = after.valueAt(back)
        val isPin = backValue > frontValue && backValue >= MIN_PINNED_TO_VALUE
        val isSkewer = frontValue > backValue && frontValue >= MIN_SKEWERED_VALUE && backValue >= MIN_PIECE_VALUE &&
            BoardVision.isWorthAttacking(after, back, attackerValue)
        return when {
            isPin -> Motif.PIN
            isSkewer -> Motif.SKEWER
            else -> null
        }
    }

    /** Takes a piece (not a pawn) that is undefended or worth more than the capturer. */
    private fun freePiece(before: Position, after: Position, move: Move): MotifHit? {
        val captured = before.pieceAt(move.to) ?: return null
        val capturer = before.pieceAt(move.from) ?: return null
        val capturedValue = BoardVision.valueOf(captured.type)
        if (capturedValue < MIN_PIECE_VALUE) return null
        val canRecapture = Attacks.isSquareAttacked(after, move.to, capturer.color.opposite)
        if (canRecapture && capturedValue <= BoardVision.valueOf(capturer.type)) return null
        return MotifHit(Motif.FREE_PIECE, square = move.to, targets = listOf(move.to))
    }

    private fun promotion(move: Move): MotifHit? =
        if (move.promotion != null) MotifHit(Motif.PROMOTION, square = move.to) else null

    // ---- Helpers -------------------------------------------------------------------------------

    /** Positions along the line, [start] first; stops at the first illegal move. */
    private fun replay(start: Position, line: List<Move>): List<Position> {
        val positions = mutableListOf(start)
        for (move in line) {
            val current = positions.last()
            if (!current.isLegal(move)) break
            positions += current.play(move)
        }
        return positions
    }

    /**
     * Net pawns the mover is up at the end of the first [LOOKAHEAD_PLIES] plies of the line,
     * so captures that are later traded back do not count.
     */
    private fun materialGain(positions: List<Position>, mover: Color, baseline: Int?): Int {
        val end = positions.take(LOOKAHEAD_PLIES + 1).last()
        val from = baseline ?: BoardVision.materialLead(positions.first(), mover)
        return (BoardVision.materialLead(end, mover) - from).coerceAtLeast(0)
    }

    private fun Position.valueAt(square: Square): Int = pieceAt(square)?.type?.let(BoardVision::valueOf) ?: 0

    private val SLIDERS = setOf(PieceType.BISHOP, PieceType.ROOK, PieceType.QUEEN)
    private const val FORK_TARGETS = 2
    private const val MIN_PIECE_VALUE = 3

    /** A pin only matters against a rook, queen or king behind; a skewer needs a rook or better in front. */
    private const val MIN_PINNED_TO_VALUE = 5
    private const val MIN_SKEWERED_VALUE = 5

    /** A pattern must net at least this many pawns; a stray pawn in a long line is not a tactic. */
    private const val MIN_TACTICAL_GAIN = 2

    /** How many of the mover's moves in the line are checked for a pattern. */
    private const val MAX_PATTERN_MOVES = 3
    private const val LOOKAHEAD_PLIES = 8
}
