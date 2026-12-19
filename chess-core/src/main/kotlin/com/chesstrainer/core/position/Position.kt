package com.chesstrainer.core.position

import com.chesstrainer.core.model.CastlingRights
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.movegen.Attacks
import com.chesstrainer.core.movegen.MoveGenerator
import kotlin.math.abs

/**
 * An immutable chess position. Every move returns a new instance.
 */
class Position internal constructor(
    private val board: Array<Piece?>,
    val sideToMove: Color,
    val castlingRights: CastlingRights,
    val enPassantSquare: Square?,
    val halfmoveClock: Int,
    val fullmoveNumber: Int,
) {
    init {
        require(board.size == Square.BOARD_SIZE) { "Board must have 64 squares" }
        require(halfmoveClock >= 0) { "Halfmove clock must be >= 0" }
        require(fullmoveNumber >= 1) { "Fullmove number must be >= 1" }
    }

    private val legalMovesCache: List<Move> by lazy { MoveGenerator.legalMoves(this) }

    // Positions are immutable, so derived values are computed once. Equality and UI checks
    // (animation, sounds, status) ask for these many times per position.
    private val fen: String by lazy { Fen.write(this) }
    private val sideToMoveInCheck: Boolean by lazy { computeInCheck(sideToMove) }

    // ---- Queries -------------------------------------------------------------------------------

    fun pieceAt(square: Square): Piece? = board[square.index]

    /** All pieces with their squares, a1 first. */
    fun pieces(): List<Pair<Square, Piece>> =
        Square.ALL.mapNotNull { square -> board[square.index]?.let { square to it } }

    fun pieces(color: Color): List<Pair<Square, Piece>> = pieces().filter { it.second.color == color }

    fun kingSquare(color: Color): Square? = Square.ALL.firstOrNull { board[it.index] == Piece(color, PieceType.KING) }

    fun isInCheck(color: Color = sideToMove): Boolean =
        if (color == sideToMove) sideToMoveInCheck else computeInCheck(color)

    private fun computeInCheck(color: Color): Boolean {
        val king = kingSquare(color) ?: return false
        return Attacks.isSquareAttacked(this, king, color.opposite)
    }

    fun legalMoves(): List<Move> = legalMovesCache

    fun isLegal(move: Move): Boolean = move in legalMovesCache

    fun isCapture(move: Move): Boolean = pieceAt(move.to) != null || isEnPassant(move)

    fun isEnPassant(move: Move): Boolean {
        val piece = pieceAt(move.from) ?: return false
        return piece.type == PieceType.PAWN && move.to == enPassantSquare && move.from.file != move.to.file
    }

    fun isCastling(move: Move): Boolean {
        val piece = pieceAt(move.from) ?: return false
        return piece.type == PieceType.KING && abs(move.to.file - move.from.file) == 2
    }

    // ---- Moves ---------------------------------------------------------------------------------

    /** Plays a legal move. Throws [IllegalArgumentException] for an illegal move. */
    fun play(move: Move): Position {
        require(isLegal(move)) { "Illegal move ${move.toUci()} in ${toFen()}" }
        return applyUnchecked(move)
    }

    /**
     * Applies a pseudo-legal move without checking king safety.
     * Only the move generator should call this.
     */
    internal fun applyUnchecked(move: Move): Position {
        val mover = checkNotNull(board[move.from.index]) { "No piece on ${move.from}" }
        val captured = board[move.to.index]
        val next = board.copyOf()

        movePieces(next, mover, move)

        val nextCastling = updatedCastlingRights(mover, move)
        val nextEnPassant = doublePushSquare(mover, move)
        val resetsClock = mover.type == PieceType.PAWN || captured != null
        return Position(
            board = next,
            sideToMove = sideToMove.opposite,
            castlingRights = nextCastling,
            enPassantSquare = nextEnPassant,
            halfmoveClock = if (resetsClock) 0 else halfmoveClock + 1,
            fullmoveNumber = if (sideToMove == Color.BLACK) fullmoveNumber + 1 else fullmoveNumber,
        )
    }

    private fun movePieces(next: Array<Piece?>, mover: Piece, move: Move) {
        if (isEnPassant(move)) {
            val capturedPawn = Square.of(move.to.file, move.from.rank)
            next[capturedPawn.index] = null
        }
        if (isCastling(move)) {
            val kingSide = move.to.file > move.from.file
            val rookFrom = Square.of(if (kingSide) 7 else 0, move.from.rank)
            val rookTo = Square.of(if (kingSide) 5 else 3, move.from.rank)
            next[rookTo.index] = next[rookFrom.index]
            next[rookFrom.index] = null
        }
        next[move.from.index] = null
        next[move.to.index] = move.promotion?.let { Piece(mover.color, it) } ?: mover
    }

    private fun updatedCastlingRights(mover: Piece, move: Move): CastlingRights {
        var rights = castlingRights
        if (mover.type == PieceType.KING) rights = rights.withoutColor(mover.color)
        rights = rights.withoutRookCorner(move.from)
        rights = rights.withoutRookCorner(move.to)
        return rights
    }

    private fun doublePushSquare(mover: Piece, move: Move): Square? {
        val isDoublePush = mover.type == PieceType.PAWN && abs(move.to.rank - move.from.rank) == 2
        return if (isDoublePush) Square.of(move.from.file, (move.from.rank + move.to.rank) / 2) else null
    }

    // ---- Identity ------------------------------------------------------------------------------

    fun toFen(): String = fen

    /**
     * Key for repetition detection: placement, side, castling, and the en passant square
     * only when an en passant capture is actually legal.
     */
    val repetitionKey: String by lazy {
        val effectiveEnPassant = enPassantSquare?.takeIf { ep ->
            legalMovesCache.any { isEnPassant(it) && it.to == ep }
        }
        listOf(
            Fen.placement(this),
            if (sideToMove == Color.WHITE) "w" else "b",
            castlingRights.toFen(),
            effectiveEnPassant?.name ?: "-",
        ).joinToString(" ")
    }

    override fun equals(other: Any?): Boolean = this === other || (other is Position && other.fen == fen)

    override fun hashCode(): Int = fen.hashCode()

    override fun toString(): String = toFen()

    companion object {
        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        val START: Position by lazy { Fen.parse(START_FEN) }

        /** Parses FEN; throws [FenException] when malformed. */
        fun fromFen(fen: String): Position = Fen.parse(fen)
    }
}
