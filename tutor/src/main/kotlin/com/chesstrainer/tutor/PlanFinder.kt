package com.chesstrainer.tutor

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.MaterialBalance
import com.chesstrainer.core.position.Position

/** The strategic idea behind a quiet best move. */
enum class Plan {
    DEFEND_THREAT,
    CASTLE,
    KING_ACTIVITY,
    PASSED_PAWN,
    TRADE_WHEN_AHEAD,
    OUTPOST,
    OPEN_FILE,
    DEVELOP,
    CENTER,
    ACTIVATE_PIECE,
}

/**
 * A plan found in the best move.
 *
 * @property square the key square: where the piece goes.
 * @property mobilityBefore squares the moved piece controlled before (for [Plan.ACTIVATE_PIECE]).
 * @property mobilityAfter squares it controls after the move.
 */
data class PlanAdvice(val plan: Plan, val square: Square, val mobilityBefore: Int = 0, val mobilityAfter: Int = 0)

/**
 * Explains a quiet best move in terms of classic plans: deal with threats, castle, develop,
 * take the centre, use open files and outposts, push passed pawns, activate the king in the
 * endgame, trade when ahead, or simply improve the worst piece. Static checks on the board only.
 */
object PlanFinder {

    /**
     * @param before the position the player faced, with the player to move.
     * @param best the engine's best move there.
     * @param threat what the opponent was threatening in [before]; null when nothing.
     * @return the most fitting plan, or null when none of the patterns applies.
     */
    fun find(before: Position, best: Move, threat: MotifHit?): PlanAdvice? {
        if (!before.isLegal(best)) return null
        val piece = before.pieceAt(best.from) ?: return null
        val after = before.play(best)
        val to = best.to
        val quiet = !before.isCapture(best) && !after.isInCheck()
        if (threat != null && quiet) return PlanAdvice(Plan.DEFEND_THREAT, best.to)
        val plan = kingAndPawnPlan(before, after, best, piece) ?: placementPlan(before, after, best, piece)
        return plan?.let { PlanAdvice(it, best.to) } ?: activation(before, after, best)
    }

    /** Castling, the king in the endgame, passed pawns and trades when ahead. */
    private fun kingAndPawnPlan(before: Position, after: Position, best: Move, piece: Piece): Plan? = when {
        before.isCastling(best) -> Plan.CASTLE
        piece.type == PieceType.KING && isEndgame(before) -> Plan.KING_ACTIVITY
        piece.type == PieceType.PAWN && isPassed(after, best.to, piece.color) -> Plan.PASSED_PAWN
        isTradeWhenAhead(before, best, piece.color) -> Plan.TRADE_WHEN_AHEAD
        else -> null
    }

    /** Where a piece or pawn goes: outposts, open files, development and the centre. */
    private fun placementPlan(before: Position, after: Position, best: Move, piece: Piece): Plan? {
        val to = best.to
        return when {
            piece.type in MINORS && isOutpost(after, to, piece.color) -> Plan.OUTPOST
            piece.type in HEAVY && best.from.file != to.file && hasNoOwnPawn(after, to.file, piece.color) -> Plan.OPEN_FILE
            piece.type in MINORS && isOpening(before) && best.from.rank == piece.color.backRank -> Plan.DEVELOP
            piece.type == PieceType.PAWN && isOpening(before) && to in CENTER -> Plan.CENTER
            else -> null
        }
    }

    /** The moved piece now controls clearly more squares. */
    private fun activation(before: Position, after: Position, move: Move): PlanAdvice? {
        val type = before.pieceAt(move.from)?.type ?: return null
        if (type == PieceType.PAWN || type == PieceType.KING) return null
        val was = mobility(before, move.from)
        val now = mobility(after, move.to)
        return if (now - was >= MIN_MOBILITY_GAIN) PlanAdvice(Plan.ACTIVATE_PIECE, move.to, was, now) else null
    }

    /** Squares the piece attacks that are not occupied by its own side. */
    private fun mobility(position: Position, square: Square): Int {
        val color = position.pieceAt(square)?.color ?: return 0
        return BoardVision.attacksFrom(position, square).count { position.pieceAt(it)?.color != color }
    }

    // ---- Board facts -----------------------------------------------------------------------------

    fun isOpening(position: Position): Boolean = position.fullmoveNumber <= OPENING_MOVES

    /** Few pieces left: at most [ENDGAME_PIECE_POINTS] points of pieces (pawns and kings aside) per side. */
    fun isEndgame(position: Position): Boolean = Color.entries.all { color ->
        position.pieces(color).sumOf { (_, piece) ->
            if (piece.type in
                PIECES
            ) {
                MaterialBalance.value(piece.type)
            } else {
                0
            }
        } <=
            ENDGAME_PIECE_POINTS
    }

    /** No enemy pawn in front of the pawn on its own or a neighbouring file. */
    fun isPassed(position: Position, square: Square, color: Color): Boolean =
        position.pieces(color.opposite).none { (s, p) ->
            p.type == PieceType.PAWN && kotlin.math.abs(s.file - square.file) <= 1 && isAhead(s, square, color)
        }

    /** Defended by an own pawn, in the opponent's half, and no enemy pawn can ever attack it. */
    private fun isOutpost(position: Position, square: Square, color: Color): Boolean {
        val relativeRank = if (color == Color.WHITE) square.rank else Square.LAST_RANK - square.rank
        if (relativeRank !in OUTPOST_RANKS) return false
        val defendedByPawn = listOf(-1, 1).any { df ->
            square.offset(df, -color.pawnDirection)?.let { position.pieceAt(it) } == com.chesstrainer.core.model.Piece(
                color,
                PieceType.PAWN,
            )
        }
        val canBeChased = position.pieces(color.opposite).any { (s, p) ->
            p.type == PieceType.PAWN && kotlin.math.abs(s.file - square.file) == 1 && isAhead(s, square, color)
        }
        return defendedByPawn && !canBeChased
    }

    /** True when [other] is further up the board than [square] from [color]'s side. */
    private fun isAhead(other: Square, square: Square, color: Color): Boolean =
        if (color == Color.WHITE) other.rank > square.rank else other.rank < square.rank

    private fun hasNoOwnPawn(position: Position, file: Int, color: Color): Boolean =
        position.pieces(color).none { (s, p) -> p.type == PieceType.PAWN && s.file == file }

    /** Ahead in material and capturing a piece of the same value: simplification. */
    private fun isTradeWhenAhead(before: Position, move: Move, color: Color): Boolean {
        val captured = before.pieceAt(move.to)?.type ?: return false
        val capturer = before.pieceAt(move.from)?.type ?: return false
        val ahead = BoardVision.materialLead(before, color) >= MIN_LEAD_FOR_TRADES
        return ahead && captured in PIECES && MaterialBalance.value(captured) == MaterialBalance.value(capturer)
    }

    private val MINORS = setOf(PieceType.KNIGHT, PieceType.BISHOP)
    private val HEAVY = setOf(PieceType.ROOK, PieceType.QUEEN)
    private val PIECES = MINORS + HEAVY
    private val CENTER = listOf("d4", "e4", "d5", "e5").mapNotNull(Square::parse).toSet()

    /** Relative ranks 5 to 7 (0-based 4..6). */
    private val OUTPOST_RANKS = 4..6
    private const val OPENING_MOVES = 12
    private const val ENDGAME_PIECE_POINTS = 13
    private const val MIN_MOBILITY_GAIN = 3
    private const val MIN_LEAD_FOR_TRADES = 2
}
