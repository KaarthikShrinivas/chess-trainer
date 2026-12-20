package com.chesstrainer.core.position

import com.chesstrainer.core.model.CastlingRights
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Piece
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square

/** Thrown when FEN text cannot be parsed into a valid position. */
class FenException(message: String) : IllegalArgumentException(message)

/** Forsyth-Edwards Notation reader and writer. */
object Fen {

    private const val MIN_FIELDS = 4
    private const val KING_FILE = 4
    private const val A_FILE = 0
    private const val H_FILE = 7
    private const val RANKS = Square.SIDE
    private const val WHITE_EN_PASSANT_RANK = 2
    private const val BLACK_EN_PASSANT_RANK = 5

    fun parse(fen: String): Position {
        val fields = fen.trim().split(Regex("\\s+"))
        if (fields.size < MIN_FIELDS) throw FenException("FEN needs at least 4 fields: '$fen'")

        val board = parsePlacement(fields[0])
        val side = parseSide(fields[1])
        val castling = CastlingRights.fromFen(fields[2]) ?: throw FenException("Bad castling field: '${fields[2]}'")
        val enPassant = parseEnPassant(fields[3])
        val halfmove = fields.getOrNull(4)?.toIntOrNull()?.takeIf { it >= 0 } ?: 0
        val fullmove = fields.getOrNull(5)?.toIntOrNull()?.takeIf { it >= 1 } ?: 1

        validateKings(board)
        val position = Position(
            board,
            side,
            playableCastling(board, castling),
            playableEnPassant(board, side, enPassant),
            halfmove,
            fullmove,
        )
        // The side that just moved cannot be in check; engines may crash on such positions.
        if (position.isInCheck(side.opposite)) throw FenException("The side not to move is in check: '$fen'")
        return position
    }

    /** Drops castling rights whose king or rook is not on its home square, so no engine is fed a false right. */
    private fun playableCastling(board: Array<Piece?>, rights: CastlingRights): CastlingRights {
        fun at(file: Int, color: Color, type: PieceType) = board[Square.of(file, color.backRank).index] == Piece(
            color,
            type,
        )
        fun can(color: Color, rookFile: Int) = at(KING_FILE, color, PieceType.KING) && at(
            rookFile,
            color,
            PieceType.ROOK,
        )
        return CastlingRights(
            whiteKingSide = rights.whiteKingSide && can(Color.WHITE, H_FILE),
            whiteQueenSide = rights.whiteQueenSide && can(Color.WHITE, A_FILE),
            blackKingSide = rights.blackKingSide && can(Color.BLACK, H_FILE),
            blackQueenSide = rights.blackQueenSide && can(Color.BLACK, A_FILE),
        )
    }

    /** Keeps the en passant square only when it fits the side to move and a pawn just double-stepped past it. */
    private fun playableEnPassant(board: Array<Piece?>, side: Color, square: Square?): Square? {
        square ?: return null
        val expectedRank = if (side == Color.WHITE) BLACK_EN_PASSANT_RANK else WHITE_EN_PASSANT_RANK
        val pawnRank = if (side == Color.WHITE) square.rank - 1 else square.rank + 1
        val pawn = board[Square.of(square.file, pawnRank).index]
        val valid =
            square.rank == expectedRank && pawn == Piece(side.opposite, PieceType.PAWN) && board[square.index] == null
        return square.takeIf { valid }
    }

    fun write(position: Position): String = listOf(
        placement(position),
        if (position.sideToMove == Color.WHITE) "w" else "b",
        position.castlingRights.toFen(),
        position.enPassantSquare?.name ?: "-",
        position.halfmoveClock.toString(),
        position.fullmoveNumber.toString(),
    ).joinToString(" ")

    /** The piece placement field only. */
    fun placement(position: Position): String =
        (RANKS - 1 downTo 0).joinToString("/") { rank -> rankToFen(position, rank) }

    // ---- Parsing helpers -----------------------------------------------------------------------

    private fun parsePlacement(field: String): Array<Piece?> {
        val rows = field.split("/")
        if (rows.size != RANKS) throw FenException("Placement needs 8 ranks: '$field'")
        val board = arrayOfNulls<Piece>(Square.BOARD_SIZE)
        rows.forEachIndexed { rowIndex, row ->
            val rank = RANKS - 1 - rowIndex
            parseRank(row, rank, board)
        }
        return board
    }

    private fun parseRank(row: String, rank: Int, board: Array<Piece?>) {
        var file = 0
        for (char in row) {
            if (char.isDigit()) {
                val empty = char.digitToInt()
                fenRequire(empty in 1..RANKS) { "Bad empty count '$char' in rank '$row'" }
                file += empty
            } else {
                val piece = Piece.fromFenChar(char) ?: throw FenException("Bad piece '$char' in rank '$row'")
                fenRequire(file < RANKS) { "Rank too long: '$row'" }
                fenRequire(!(piece.type == PieceType.PAWN && rank.isBackRank())) { "Pawn on back rank in '$row'" }
                board[Square.of(file, rank).index] = piece
                file++
            }
        }
        fenRequire(file == RANKS) { "Rank must cover 8 files: '$row'" }
    }

    private fun Int.isBackRank(): Boolean = this == Square.FIRST_RANK || this == Square.LAST_RANK

    /** Like [require], but throws the [FenException] callers expect. */
    private inline fun fenRequire(condition: Boolean, message: () -> String) {
        if (!condition) throw FenException(message())
    }

    private fun parseSide(field: String): Color = when (field) {
        "w" -> Color.WHITE
        "b" -> Color.BLACK
        else -> throw FenException("Bad side to move: '$field'")
    }

    private fun parseEnPassant(field: String): Square? {
        if (field == "-") return null
        val square = Square.parse(field) ?: throw FenException("Bad en passant square: '$field'")
        if (square.rank != WHITE_EN_PASSANT_RANK && square.rank != BLACK_EN_PASSANT_RANK) {
            throw FenException(
                "En passant square must be on rank 3 or 6: '$field'",
            )
        }
        return square
    }

    private fun validateKings(board: Array<Piece?>) {
        Color.entries.forEach { color ->
            val count = board.count { it == Piece(color, PieceType.KING) }
            if (count != 1) throw FenException("Expected exactly one $color king, found $count")
        }
    }

    // ---- Writing helpers -----------------------------------------------------------------------

    private fun rankToFen(position: Position, rank: Int): String = buildString {
        var empty = 0
        for (file in 0 until RANKS) {
            val piece = position.pieceAt(Square.of(file, rank))
            if (piece == null) {
                empty++
            } else {
                if (empty > 0) append(empty).also { empty = 0 }
                append(piece.fenChar)
            }
        }
        if (empty > 0) append(empty)
    }
}
