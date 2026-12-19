package com.chesstrainer.bots.calibration

import com.chesstrainer.bots.BotMoveSelector
import com.chesstrainer.bots.BotPlayer
import com.chesstrainer.bots.BotProfile
import com.chesstrainer.bots.BotStrength
import com.chesstrainer.bots.BotStyle
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.position.MaterialBalance
import com.chesstrainer.engine.EngineConfig
import com.chesstrainer.engine.NativeEngineProcess
import com.chesstrainer.engine.SearchLimit
import com.chesstrainer.engine.UciChessEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import kotlin.math.log10
import kotlin.random.Random
import kotlin.test.Test

/**
 * Bot calibration tool, skipped unless -Dcalib.plan is given. Plays bot strengths against
 * Stockfish's Elo-limited levels (or against each other) and appends Elo estimates to a file.
 *
 * Example:
 *   ./gradlew :bots:test --tests '*CalibrationRun*' -Dcalib.stockfish=/path/to/stockfish \
 *     -Dcalib.plan="Lena:6:4:65:0.045@SF1500;Dax:4:5:120:0.1@Lena" -Dcalib.games=20
 * Plan entries are name:depth:candidates:temperature:randomChance@opponent, where opponent is
 * SF<elo> (1320..3190) or the name of an earlier entry.
 */
class CalibrationRun {

    private val sf = File(System.getProperty("calib.stockfish", "stockfish"))
    private val out = File(System.getProperty("calib.out", "build/calibration.txt"))
    private val gamesPerPair = System.getProperty("calib.games", "20").toInt()
    private val anchorMs = System.getProperty("calib.anchorMs", "800").toLong()
    private val parallel = 4

    private val openings = listOf(
        "e4 e5", "e4 c5", "d4 d5", "d4 Nf6", "c4 e5", "Nf3 d5", "e4 e6", "e4 c6", "d4 f5", "e4 d5", "c4 c5", "g3 d5",
    )

    sealed interface Player {
        val name: String
    }
    data class Bot(val strength: BotStrength, override val name: String) : Player
    data class Anchor(val elo: Int) : Player {
        override val name = "SF$elo"
    }

    /** One side of a game: returns its move for a position. */
    private interface Mover : AutoCloseable {
        suspend fun move(game: Game): Move?
    }

    private fun mover(player: Player, seed: Int): Mover = when (player) {
        is Bot -> object : Mover {
            val engine = UciChessEngine({ NativeEngineProcess(sf) }, EngineConfig(threads = 1, hashMb = 16))
            val bot = BotPlayer(engine, BotMoveSelector(Random(seed)))
            val profile = BotProfile(
                "calibration",
                player.name,
                BotProfile.MIN_RATING,
                BotStyle.BALANCED,
                "",
                player.strength,
            )
            override suspend fun move(game: Game) = bot.chooseMove(game.position, profile)
            override fun close() = engine.close()
        }

        is Anchor -> object : Mover {
            val engine = UciChessEngine(
                { NativeEngineProcess(sf) },
                EngineConfig(
                    threads = 1,
                    hashMb = 16,
                    extraOptions = mapOf("UCI_LimitStrength" to "true", "UCI_Elo" to player.elo.toString()),
                ),
            )
            override suspend fun move(game: Game) =
                engine.search(game.position, SearchLimit(moveTimeMs = anchorMs)).bestMove
            override fun close() = engine.close()
        }
    }

    /** Score for [a] in one game (1, 0.5, 0). */
    private suspend fun play(a: Player, b: Player, aIsWhite: Boolean, opening: String, seed: Int): Double {
        val ma = mover(a, seed)
        val mb = mover(b, seed + 1)
        try {
            var game = opening.split(" ").fold(Game.new()) { g, s -> g.playSan(s)!! }
            while (!game.isOver && game.ply < MAX_PLY) {
                val whiteToMove = game.position.sideToMove == Color.WHITE
                val mover = if (whiteToMove == aIsWhite) ma else mb
                val move = mover.move(game) ?: break
                game = game.play(move)
                adjudicate(game)?.let { return if ((it == Color.WHITE) == aIsWhite) 1.0 else 0.0 }
            }
            return when (game.result) {
                GameResult.WHITE_WINS -> if (aIsWhite) 1.0 else 0.0
                GameResult.BLACK_WINS -> if (aIsWhite) 0.0 else 1.0
                else -> 0.5
            }
        } finally {
            ma.close()
            mb.close()
        }
    }

    /** A side ten or more points of material ahead is scored as the winner, to keep runs short. */
    private fun adjudicate(game: Game): Color? {
        val lead = MaterialBalance.of(game.position).whiteLead
        return when {
            lead >= ADJUDICATION_LEAD -> Color.WHITE
            lead <= -ADJUDICATION_LEAD -> Color.BLACK
            else -> null
        }
    }

    private fun eloDiff(score: Double): Double {
        val s = score.coerceIn(0.02, 0.98)
        return -400 * log10(1 / s - 1)
    }

    private fun match(a: Player, b: Player) = runBlocking(Dispatchers.IO) {
        val gate = Semaphore(parallel)
        val jobs = (0 until gamesPerPair).map { i ->
            async {
                gate.withPermit {
                    play(
                        a,
                        b,
                        aIsWhite = i % 2 == 0,
                        opening = openings[(i / 2) % openings.size],
                        seed = i * 7,
                    )
                }
            }
        }
        val score = jobs.awaitAll().sum() / gamesPerPair
        val line = "%s vs %s: %.1f/%d = %.3f -> diff %+.0f".format(
            a.name,
            b.name,
            score * gamesPerPair,
            gamesPerPair,
            score,
            eloDiff(score),
        )
        println(line)
        out.parentFile.mkdirs()
        out.appendText(line + "\n")
    }

    @Test
    fun run() {
        val plan = System.getProperty("calib.plan") ?: return
        // plan format: "name:depth:candidates:temp:random@opponent;..." opponent = SF<elo> or name of an earlier bot
        val bots = mutableMapOf<String, Bot>()
        plan.split(';').filter { it.isNotBlank() }.forEach { entry ->
            val (spec, opponent) = entry.split('@')
            val p = spec.split(':')
            val bot = Bot(BotStrength(p[1].toInt(), p[2].toInt(), p[3].toDouble(), p[4].toDouble()), p[0])
            bots[bot.name] = bot
            val other: Player = if (opponent.startsWith("SF")) {
                Anchor(opponent.drop(2).toInt())
            } else {
                bots.getValue(
                    opponent,
                )
            }
            match(bot, other)
        }
    }

    private companion object {
        const val MAX_PLY = 300
        const val ADJUDICATION_LEAD = 10
    }
}
