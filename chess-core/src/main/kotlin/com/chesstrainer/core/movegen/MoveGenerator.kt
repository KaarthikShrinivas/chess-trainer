package com.chesstrainer.core.movegen

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position

/** Generates legal moves for a position. */
object MoveGenerator {

    fun legalMoves(position: Position): List<Move> {
        val mover = position.sideToMove
        return pseudoLegalMoves(position).filter { move ->
            !position.applyUnchecked(move).isInCheck(mover)
        }
    }

    private fun pseudoLegalMoves(position: Position): List<Move> {
        val moves = ArrayList<Move>(INITIAL_CAPACITY)
        position.pieces(position.sideToMove).forEach { (square, piece) ->
            when (piece.type) {
                PieceType.PAWN -> addPawnMoves(position, square, piece.color, moves)

                PieceType.KNIGHT -> addStepMoves(position, square, piece.color, Attacks.KNIGHT_OFFSETS, moves)

                PieceType.BISHOP -> addSlideMoves(position, square, piece.color, Attacks.BISHOP_DIRECTIONS, moves)

                PieceType.ROOK -> addSlideMoves(position, square, piece.color, Attacks.ROOK_DIRECTIONS, moves)

                PieceType.QUEEN -> addSlideMoves(position, square, piece.color, QUEEN_DIRECTIONS, moves)

                PieceType.KING -> {
                    addStepMoves(position, square, piece.color, Attacks.KING_OFFSETS, moves)
                    addCastlingMoves(position, square, piece.color, moves)
                }
            }
        }
        return moves
    }

    // ---- Pawns ---------------------------------------------------------------------------------

    private fun addPawnMoves(position: Position, from: Square, color: Color, moves: MutableList<Move>) {
        val dir = color.pawnDirection
        val oneStep = from.offset(0, dir)
        if (oneStep != null && position.pieceAt(oneStep) == null) {
            addPawnMove(from, oneStep, color, moves)
            val twoStep = from.offset(0, 2 * dir)
            if (from.rank == color.pawnStartRank && twoStep != null && position.pieceAt(twoStep) == null) {
                moves.add(Move(from, twoStep))
            }
        }
        for (fileDelta in listOf(-1, 1)) {
            val target = from.offset(fileDelta, dir) ?: continue
            val victim = position.pieceAt(target)
            val isCapture = victim != null && victim.color != color
            val isEnPassant = target == position.enPassantSquare &&
                position.pieceAt(Square.of(target.file, from.rank)) == Piece(color.opposite, PieceType.PAWN)
            if (isCapture || isEnPassant) addPawnMove(from, target, color, moves)
        }
    }

    private fun addPawnMove(from: Square, to: Square, color: Color, moves: MutableList<Move>) {
        if (to.rank == color.promotionRank) {
            PROMOTION_ORDER.forEach { moves.add(Move(from, to, it)) }
        } else {
            moves.add(Move(from, to))
        }
    }

    // ---- Pieces --------------------------------------------------------------------------------

    private fun addStepMoves(
        position: Position,
        from: Square,
        color: Color,
        offsets: List<Pair<Int, Int>>,
        moves: MutableList<Move>,
    ) {
        offsets.forEach { (df, dr) ->
            val target = from.offset(df, dr) ?: return@forEach
            if (position.pieceAt(target)?.color != color) moves.add(Move(from, target))
        }
    }

    private fun addSlideMoves(
        position: Position,
        from: Square,
        color: Color,
        directions: List<Pair<Int, Int>>,
        moves: MutableList<Move>,
    ) {
        directions.forEach { (df, dr) ->
            var target = from.offset(df, dr)
            while (target != null) {
                val occupant = position.pieceAt(target)
                if (occupant == null) {
                    moves.add(Move(from, target))
                } else {
                    if (occupant.color != color) moves.add(Move(from, target))
                    break
                }
                target = target.offset(df, dr)
            }
        }
    }

    // ---- Castling ------------------------------------------------------------------------------

    private fun addCastlingMoves(position: Position, kingSquare: Square, color: Color, moves: MutableList<Move>) {
        val homeSquare = Square.of(KING_FILE, color.backRank)
        if (kingSquare != homeSquare || position.isInCheck(color)) return
        val rights = position.castlingRights
        if (rights.kingSide(color)) {
            tryCastle(
                position,
                color,
                rookFile = H_FILE,
                emptyFiles = listOf(F_FILE, G_FILE),
                safeFiles = listOf(F_FILE, G_FILE),
                kingTargetFile = G_FILE,
                moves,
            )
        }
        if (rights.queenSide(color)) {
            tryCastle(
                position,
                color,
                rookFile = A_FILE,
                emptyFiles = listOf(B_FILE, C_FILE, D_FILE),
                safeFiles = listOf(D_FILE, C_FILE),
                kingTargetFile = C_FILE,
                moves,
            )
        }
    }

    @Suppress("LongParameterList")
    private fun tryCastle(
        position: Position,
        color: Color,
        rookFile: Int,
        emptyFiles: List<Int>,
        safeFiles: List<Int>,
        kingTargetFile: Int,
        moves: MutableList<Move>,
    ) {
        val rank = color.backRank
        if (position.pieceAt(Square.of(rookFile, rank)) != Piece(color, PieceType.ROOK)) return
        if (emptyFiles.any { position.pieceAt(Square.of(it, rank)) != null }) return
        if (safeFiles.any { Attacks.isSquareAttacked(position, Square.of(it, rank), color.opposite) }) return
        moves.add(Move(Square.of(KING_FILE, rank), Square.of(kingTargetFile, rank)))
    }

    private const val INITIAL_CAPACITY = 48
    private const val KING_FILE = 4
    private const val A_FILE = 0
    private const val B_FILE = 1
    private const val C_FILE = 2
    private const val D_FILE = 3
    private const val F_FILE = 5
    private const val G_FILE = 6
    private const val H_FILE = 7
    private val QUEEN_DIRECTIONS = Attacks.ROOK_DIRECTIONS + Attacks.BISHOP_DIRECTIONS
    private val PROMOTION_ORDER = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
}
