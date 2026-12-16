package com.chesstrainer.bots

import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.EngineLine
import kotlin.math.exp
import kotlin.random.Random

/**
 * Picks a bot's move from the engine's candidate lines.
 *
 * Each candidate gets weight exp(-(loss) / temperature), where loss is how much worse it is than
 * the best candidate after the style bonus. Weak bots have a high temperature, so they often pick
 * worse moves; strong bots almost always pick the best one.
 */
class BotMoveSelector(private val random: Random = Random.Default) {

    fun select(position: Position, candidates: List<EngineLine>, profile: BotProfile): Move {
        val legalMoves = position.legalMoves()
        require(legalMoves.isNotEmpty()) { "No legal moves in ${position.toFen()}" }

        val strength = profile.strength
        val usable = candidates.filter { line -> line.firstMove?.let(position::isLegal) == true }
        if (usable.isEmpty() || random.nextDouble() < strength.randomMoveChance) {
            return legalMoves.random(random)
        }
        return weightedPick(position, usable, profile.style, strength.temperatureCp)
    }

    private fun weightedPick(position: Position, lines: List<EngineLine>, style: BotStyle, temperature: Double): Move {
        val scored = lines.map { line ->
            val move = checkNotNull(line.firstMove)
            move to (line.score.centipawns + StyleBias.bonus(position, move, style))
        }
        val best = scored.maxOf { it.second }
        val weights = scored.map { (_, score) -> exp((score - best) / temperature) }
        var roll = random.nextDouble() * weights.sum()
        scored.forEachIndexed { index, (move, _) ->
            roll -= weights[index]
            if (roll <= 0) return move
        }
        return scored.last().first
    }
}
