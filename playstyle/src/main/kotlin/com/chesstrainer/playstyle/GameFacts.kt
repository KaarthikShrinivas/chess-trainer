package com.chesstrainer.playstyle

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.PieceType
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import com.chesstrainer.review.GameReview
import com.chesstrainer.review.MoveClass
import com.chesstrainer.review.OpeningBook
import com.chesstrainer.review.Sacrifice
import kotlin.math.abs

/** One of the user's games, ready for style analysis. [review] is null when not analysed yet. */
data class GameSample(val game: Game, val userColor: Color, val review: GameReview?)

enum class Outcome { WIN, DRAW, LOSS }

/** What the user did in one game. Only the user's own moves are counted. */
data class GameFacts(
    val color: Color,
    val outcome: Outcome?,
    val userMoves: Int,
    val plies: Int,
    val captures: Int,
    val checks: Int,
    val sacrifices: Int,
    /** Pawn pushes into the opponent's half near the opponent's king: a sign of attacking play. */
    val pawnStorms: Int,
    val earlyQueenMove: Boolean,
    val oppositeCastling: Boolean,
    val firstMove: String?,
    /** Opening family, e.g. "Italian Game"; null when the game left theory at once. */
    val openingFamily: String?,
    val reachedEndgame: Boolean,
    /** Move accuracies by phase; empty when the game has no review. */
    val accuracyByPhase: Map<GamePhase, List<Double>>,
    /** Count of each move class the user played; empty when the game has no review. */
    val classCounts: Map<MoveClass, Int>,
    /** Phase of each of the user's errors (mistakes, blunders, misses). */
    val errorPhases: List<GamePhase>,
) {
    val isReviewed: Boolean get() = classCounts.isNotEmpty()
    fun count(moveClass: MoveClass): Int = classCounts[moveClass] ?: 0
}

/** Extracts [GameFacts] from a game. Pure: no engine, no IO. */
object GameFactsExtractor {

    private const val EARLY_QUEEN_PLIES = 10
    private const val STORM_FILE_REACH = 2

    /** A pawn reaching this rank (0-based, own side's view: the 5th rank) counts as a storm. */
    private const val STORM_MIN_RANK = 4
    private const val KING_FILE = 4
    private const val OPENING_SEARCH_PLIES = 24
    private val SERIOUS_ERRORS = setOf(MoveClass.MISTAKE, MoveClass.BLUNDER, MoveClass.MISS)

    fun extract(sample: GameSample, book: OpeningBook): GameFacts {
        val game = sample.game
        val me = sample.userColor
        val moves = userMoves(game, me)
        val phases = (0 until game.ply).map { GamePhase.of(game.positionAt(it), it) }
        return GameFacts(
            color = me,
            outcome = outcomeFor(game.result, me),
            userMoves = moves.size,
            plies = game.ply,
            captures = moves.count { it.before.isCapture(it.move) },
            checks = moves.count { game.positionAt(it.ply + 1).isInCheck() },
            sacrifices = moves.count { Sacrifice.isSacrifice(it.before, it.move) },
            pawnStorms = moves.count { isPawnStorm(it.before, it.move, me) },
            earlyQueenMove = moves.any {
                it.ply < EARLY_QUEEN_PLIES &&
                    it.before.pieceAt(it.move.from)?.type == PieceType.QUEEN
            },
            oppositeCastling = hasOppositeCastling(game),
            firstMove = if (me == Color.WHITE) game.sanMoves.firstOrNull() else null,
            openingFamily = openingFamily(game, book),
            reachedEndgame =
            phases.contains(GamePhase.ENDGAME) || GamePhase.of(game.position, game.ply) == GamePhase.ENDGAME,
            accuracyByPhase = sample.review?.let { accuracyByPhase(it, me, phases) }.orEmpty(),
            classCounts = sample.review?.moves?.filter { it.color == me }?.groupingBy { it.moveClass }?.eachCount().orEmpty(),
            errorPhases = sample.review?.moves
                ?.filter { it.color == me && it.moveClass in SERIOUS_ERRORS }
                ?.map { phases[it.ply - 1] }
                .orEmpty(),
        )
    }

    private fun outcomeFor(result: GameResult, me: Color): Outcome? = when (result) {
        GameResult.DRAW -> Outcome.DRAW
        GameResult.UNKNOWN -> null
        GameResult.winFor(me) -> Outcome.WIN
        else -> Outcome.LOSS
    }

    /** A move by the user: [ply] counts from 0, [before] is the position it was played in. */
    private data class UserMove(val ply: Int, val before: Position, val move: Move)

    private fun userMoves(game: Game, me: Color): List<UserMove> = game.moves.indices
        .map { UserMove(it, game.positionAt(it), game.moves[it]) }
        .filter { it.before.sideToMove == me }

    private fun isPawnStorm(before: Position, move: Move, me: Color): Boolean {
        if (before.pieceAt(move.from)?.type != PieceType.PAWN) return false
        val enemyKing = before.kingSquare(me.opposite) ?: return false
        val relativeRank = if (me == Color.WHITE) move.to.rank else Square.LAST_RANK - move.to.rank
        return relativeRank >= STORM_MIN_RANK && abs(move.to.file - enemyKing.file) <= STORM_FILE_REACH
    }

    /** Kings castled on different wings, the classic race-to-attack setup. */
    private fun hasOppositeCastling(game: Game): Boolean {
        val castleFiles = mutableMapOf<Color, Int>()
        game.moves.forEachIndexed { index, move ->
            val before = game.positionAt(index)
            if (before.isCastling(move)) castleFiles[before.sideToMove] = move.to.file
        }
        val white = castleFiles[Color.WHITE] ?: return false
        val black = castleFiles[Color.BLACK] ?: return false
        return (white > KING_FILE) != (black > KING_FILE)
    }

    /** Family of the deepest named opening position, e.g. "Sicilian Defense" from "Sicilian Defense: Najdorf". */
    private fun openingFamily(game: Game, book: OpeningBook): String? = (minOf(game.ply, OPENING_SEARCH_PLIES) downTo 1)
        .firstNotNullOfOrNull { book.lookup(game.positionAt(it)) }
        ?.name?.substringBefore(':')?.trim()

    private fun accuracyByPhase(review: GameReview, me: Color, phases: List<GamePhase>): Map<GamePhase, List<Double>> =
        review.moves.filter { it.color == me }.groupBy({ phases[it.ply - 1] }, { it.accuracy })
}
