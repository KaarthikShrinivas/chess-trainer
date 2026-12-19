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
    private const val PIECE_LETTERS = "KQRBN"
    private val SEPARATORS = Regex("[x:-]")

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

    private fun findCastle(position: Position, kingSide: Boolean): Move? = position.legalMoves().firstOrNull { move ->
        position.isCastling(move) && (move.to.file > move.from.file) == kingSide
    }

    private fun parseRegularMove(position: Position, text: String): Move? {
        val parts = SanParts.parse(text) ?: return null
        return position.legalMoves().singleOrNull { move -> parts.matches(position, move) }
    }

    /** A regular (non-castling) SAN move split into its piece, target, promotion and disambiguation hints. */
    private class SanParts(
        val pieceType: PieceType,
        val target: Square,
        val promotion: PieceType?,
        val hintFile: Int?,
        val hintRank: Int?,
    ) {
        fun matches(position: Position, move: Move): Boolean = move.to == target &&
            position.pieceAt(move.from)?.type == pieceType &&
            move.promotion == promotion &&
            (hintFile == null || move.from.file == hintFile) &&
            (hintRank == null || move.from.rank == hintRank)

        companion object {
            fun parse(text: String): SanParts? {
                val letter = text[0]
                val pieceType = if (letter in PIECE_LETTERS) PieceType.fromSymbol(letter) else PieceType.PAWN
                if (pieceType == null) return null
                val withPromotion = if (pieceType == PieceType.PAWN) text else text.substring(1)
                val promotion = parsePromotion(withPromotion, pieceType)
                val unpromoted = if (promotion == null) withPromotion else withPromotion.replace(PROMOTION_SUFFIX, "")
                val body = unpromoted.replace(SEPARATORS, "")
                val target = body.takeLast(2).takeIf { body.length >= 2 }?.let(Square::parse)
                val hint = body.dropLast(2)
                if (target == null || hint.any { !it.isFileLetter() && !it.isRankDigit() }) return null
                return SanParts(
                    pieceType = pieceType,
                    target = target,
                    promotion = promotion,
                    hintFile = hint.firstOrNull { it.isFileLetter() }?.let { it - 'a' },
                    hintRank = hint.firstOrNull { it.isRankDigit() }?.let { it - '1' },
                )
            }

            private fun Char.isFileLetter() = this in 'a'..'h'

            private fun Char.isRankDigit() = this in '1'..'8'
        }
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
