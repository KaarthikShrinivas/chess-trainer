package com.chesstrainer.core.game

import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.notation.San
import com.chesstrainer.core.position.Position

/**
 * An immutable game: the start position plus the moves played.
 * Rule-based endings are detected automatically; resignation, timeout and agreed draws are set explicitly.
 */
class Game private constructor(
    val startPosition: Position,
    private val positions: List<Position>,
    val moves: List<Move>,
    val sanMoves: List<String>,
    private val manualEnd: Pair<GameStatus, GameResult>?,
) {
    val position: Position
        get() = positions.last()

    val ply: Int
        get() = moves.size

    /** Position before ply [index] (0 = start position). */
    fun positionAt(index: Int): Position {
        require(index in positions.indices) { "Ply $index out of range 0..${positions.lastIndex}" }
        return positions[index]
    }

    val status: GameStatus by lazy { manualEnd?.first ?: ruleStatus() }

    val result: GameResult by lazy { manualEnd?.second ?: ruleResult() }

    val isOver: Boolean
        get() = status != GameStatus.ONGOING

    // ---- Playing -------------------------------------------------------------------------------

    fun play(move: Move): Game {
        check(!isOver) { "Game is over: $status" }
        val san = San.write(position, move)
        val next = position.play(move)
        return Game(startPosition, positions + next, moves + move, sanMoves + san, null)
    }

    /** Plays a SAN move; returns null when it is not legal here. */
    fun playSan(san: String): Game? = San.parse(position, san)?.let { play(it) }

    /**
     * The game as it was after [targetPly] moves (clamped to 0..ply), in one step.
     * Used to play on from an earlier position.
     */
    fun atPly(targetPly: Int): Game {
        val keep = targetPly.coerceIn(0, ply)
        if (keep == ply) return this
        return Game(startPosition, positions.take(keep + 1), moves.take(keep), sanMoves.take(keep), null)
    }

    /** Takes back the last move; returns this game when there is nothing to undo. */
    fun undo(): Game {
        if (moves.isEmpty()) return this
        return Game(startPosition, positions.dropLast(1), moves.dropLast(1), sanMoves.dropLast(1), null)
    }

    fun resign(color: Color): Game = endManually(GameStatus.RESIGNATION, GameResult.winFor(color.opposite))

    /**
     * [color] ran out of time. It is a draw when the opponent lacks mating material (a lone king,
     * or king and one knight or bishop), as on the major chess sites.
     */
    fun timeout(color: Color): Game {
        val result = if (lacksMatingMaterial(color.opposite)) GameResult.DRAW else GameResult.winFor(color.opposite)
        return endManually(GameStatus.TIMEOUT, result)
    }

    private fun lacksMatingMaterial(color: Color): Boolean {
        val others = position.pieces(color).map { it.second.type }.filter { it != PieceType.KING }
        return others.isEmpty() || (others.size == 1 && others.single() in MINOR_PIECES)
    }

    fun agreeDraw(): Game = endManually(GameStatus.DRAW_AGREED, GameResult.DRAW)

    private fun endManually(status: GameStatus, result: GameResult): Game {
        check(!isOver) { "Game is over: ${this.status}" }
        return Game(startPosition, positions, moves, sanMoves, status to result)
    }

    // ---- Rules ---------------------------------------------------------------------------------

    private fun ruleStatus(): GameStatus = when {
        position.legalMoves().isEmpty() && position.isInCheck() -> GameStatus.CHECKMATE
        position.legalMoves().isEmpty() -> GameStatus.STALEMATE
        hasInsufficientMaterial(position) -> GameStatus.INSUFFICIENT_MATERIAL
        position.halfmoveClock >= FIFTY_MOVE_HALFMOVES -> GameStatus.FIFTY_MOVE_RULE
        isThreefoldRepetition() -> GameStatus.THREEFOLD_REPETITION
        else -> GameStatus.ONGOING
    }

    private fun ruleResult(): GameResult = when (status) {
        GameStatus.ONGOING -> GameResult.UNKNOWN
        GameStatus.CHECKMATE -> GameResult.winFor(position.sideToMove.opposite)
        else -> GameResult.DRAW
    }

    private fun isThreefoldRepetition(): Boolean {
        val key = position.repetitionKey
        return positions.count { it.repetitionKey == key } >= REPETITION_COUNT
    }

    companion object {
        private const val FIFTY_MOVE_HALFMOVES = 100
        private const val REPETITION_COUNT = 3
        private val MINOR_PIECES = setOf(PieceType.BISHOP, PieceType.KNIGHT)

        fun new(start: Position = Position.START): Game = Game(start, listOf(start), emptyList(), emptyList(), null)

        /** K v K, K+minor v K, or K+B v K+B with bishops on the same colour. */
        fun hasInsufficientMaterial(position: Position): Boolean {
            val nonKings = position.pieces().filter { it.second.type != PieceType.KING }
            if (nonKings.isEmpty()) return true
            if (nonKings.size == 1) {
                return nonKings.single().second.type in MINOR_PIECES
            }
            val allBishops = nonKings.all { it.second.type == PieceType.BISHOP }
            return allBishops && nonKings.map { it.first.isDark }.distinct().size == 1
        }
    }
}
