package com.chesstrainer.core.notation

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position

/** Standard Algebraic Notation reader and writer. */
object San {

    private const val KING_SIDE_CASTLE = "O-O"
    private const val QUEEN_SIDE_CASTLE = "O-O-O"
    private const val EN_PASSANT_SUFFIX = "e.p."
    private val PROMOTION_SUFFIX = Regex("=?([QRBNqrbn])$")
    private val PIECE_LETTERS = "KQRBN"

    // ---- Writing -------------------------------------------------------------------------------

    /** SAN for a legal move, including "+" or "#". Throws for an illegal move. */
    fun write(position: Position, move: Move): String {
        require(position.isLegal(move)) { "Illegal move ${move.toUci()}" }
        val base = baseSan(position, move)
        val after = position.play(move)
        val suffix = when {
            !after.isInCheck() -> ""
            after.legalMoves().isEmpty() -> "#"
            else -> "+"
        }
        return base + suffix
    }

    private fun baseSan(position: Position, move: Move): String {
        if (position.isCastling(move)) {
            return if (move.to.file > move.from.file) KING_SIDE_CASTLE else QUEEN_SIDE_CASTLE
        }
        val piece = checkNotNull(position.pieceAt(move.from))
        val capture = position.isCapture(move)
        return buildString {
            if (piece.type == PieceType.PAWN) {
                if (capture) append('a' + move.from.file)
            } else {
                append(piece.type.sanLetter)
                append(disambiguation(position, move, piece.type))
            }
            if (capture) append('x')
            append(move.to.name)
            move.promotion?.let { append('=').append(it.sanLetter) }
        }
    }

    private fun disambiguation(position: Position, move: Move, type: PieceType): String {
        val rivals = position.legalMoves().filter { other ->
            other.to == move.to && other.from != move.from && position.pieceAt(other.from)?.type == type
        }
        if (rivals.isEmpty()) return ""
        val fileUnique = rivals.none { it.from.file == move.from.file }
        val rankUnique = rivals.none { it.from.rank == move.from.rank }
        return when {
            fileUnique -> ('a' + move.from.file).toString()
            rankUnique -> (move.from.rank + 1).toString()
            else -> move.from.name
        }
    }

    // ---- Parsing -------------------------------------------------------------------------------

    /**
     * Parses SAN into a legal move, or null when it is malformed, illegal or ambiguous.
     * Accepts common variants: "0-0", missing "x", missing "=", trailing "+", "#", "!" and "?".
     */
    fun parse(position: Position, san: String): Move? {
        val clean = san.trim().removeSuffix(EN_PASSANT_SUFFIX).trim().trimEnd('+', '#', '!', '?').replace('0', 'O')
        if (clean.isEmpty()) return null
        return when (clean) {
            KING_SIDE_CASTLE -> findCastle(position, kingSide = true)
            QUEEN_SIDE_CASTLE -> findCastle(position, kingSide = false)
            else -> parseRegularMove(position, clean)
        }
    }

    private fun findCastle(position: Position, kingSide: Boolean): Move? =
        position.legalMoves().firstOrNull { move ->
            position.isCastling(move) && (move.to.file > move.from.file) == kingSide
        }

    private fun parseRegularMove(position: Position, text: String): Move? {
        val pieceType = if (text[0] in PIECE_LETTERS) PieceType.fromSymbol(text[0]) else PieceType.PAWN
        var body = if (pieceType == PieceType.PAWN) text else text.substring(1)

        val promotion = parsePromotion(body, pieceType)
        if (promotion != null) body = body.replace(PROMOTION_SUFFIX, "")

        body = body.replace("x", "").replace("-", "").replace(":", "")
        if (body.length < 2) return null
        val target = Square.parse(body.takeLast(2)) ?: return null
        val hint = body.dropLast(2)
        val hintFile = hint.firstOrNull { it in 'a'..'h' }?.let { it - 'a' }
        val hintRank = hint.firstOrNull { it in '1'..'8' }?.let { it - '1' }
        if (hint.any { it !in 'a'..'h' && it !in '1'..'8' }) return null

        val candidates = position.legalMoves().filter { move ->
            move.to == target &&
                position.pieceAt(move.from)?.type == pieceType &&
                move.promotion == promotion &&
                (hintFile == null || move.from.file == hintFile) &&
                (hintRank == null || move.from.rank == hintRank)
        }
        return candidates.singleOrNull()
    }

    private fun parsePromotion(body: String, pieceType: PieceType?): PieceType? {
        if (pieceType != PieceType.PAWN) return null
        val match = PROMOTION_SUFFIX.find(body) ?: return null
        // A bare trailing "b" could be a file letter, so only accept a lowercase letter after "=".
        val letter = match.groupValues[1].first()
        val hasEquals = match.value.startsWith("=")
        if (letter.isLowerCase() && !hasEquals) return null
        return PieceType.fromSymbol(letter)
    }
}
