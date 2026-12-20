package com.chesstrainer.tutor

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import kotlin.math.abs

/** Facts about an engine line that plans depend on: material at the end, where the king ends up. */
internal object LineFacts {

    /** Plies of the line checked for a won pawn (same horizon as tactics). */
    private const val MATERIAL_PLIES = 8

    /** Centre of the board (3.5) doubled. */
    private const val CENTRE_TWICE = 7

    /** [centreDistance] of the squares c3 to f6. */
    private const val CENTRAL_ZONE = 3

    /**
     * The line is a pawn up on [baseline] after its first plies (more would be a tactic) and still at
     * least a pawn up at its end, so the pawn is not simply given back.
     */
    fun winsAPawn(before: Position, line: List<Move>, baseline: Int): Boolean {
        val color = before.sideToMove
        val positions = replay(before, line)
        if (positions.size <= 1) return false
        val atHorizon = BoardVision.materialLead(positions.take(MATERIAL_PLIES + 1).last(), color) - baseline
        val atEnd = BoardVision.materialLead(positions.last(), color) - baseline
        return atHorizon == 1 && atEnd >= 1
    }

    /** The king steps towards the centre, is still nearer to it at the end of the line, and ends on c3-f6. */
    fun kingGoesActive(before: Position, line: List<Move>): Boolean {
        val color = before.sideToMove
        val start = before.kingSquare(color) ?: return false
        val first = line.firstOrNull()?.to ?: return false
        val end = replay(before, line).last().kingSquare(color) ?: return false
        val endsCentral = centreDistance(end) <= CENTRAL_ZONE
        return centreDistance(first) < centreDistance(start) && centreDistance(end) < centreDistance(start) &&
            endsCentral
    }

    /** [start] and the position after each legal move of [line], stopping at the first illegal one. */
    fun replay(start: Position, line: List<Move>): List<Position> {
        val positions = mutableListOf(start)
        for (move in line) {
            val current = positions.last()
            if (!current.isLegal(move)) break
            positions += current.play(move)
        }
        return positions
    }

    /** Twice the king-step distance to the four centre squares, so it stays an integer. */
    private fun centreDistance(square: Square): Int =
        maxOf(abs(2 * square.file - CENTRE_TWICE), abs(2 * square.rank - CENTRE_TWICE))
}
