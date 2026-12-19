package com.chesstrainer.bots

/**
 * The built-in bots, weakest first. Names and personalities are original to this app.
 *
 * Calibration (2026-12-19): each strength was played against Stockfish 19 with UCI_LimitStrength
 * at the UCI_Elo nearest its rating (0.8 s a move), 20 to 60 games, and tuned until the score
 * matched. Bots below 1320 (Stockfish's lowest level) were measured against the next bot up.
 * Expect about ±150 points of error; the lowest bot is only known to be weaker than 300.
 * Re-run with bots/src/test/.../calibration/CalibrationRun.kt.
 */
object BotCatalog {

    val all: List<BotProfile> = listOf(
        bot("sprout", "Sprout", 250, BotStyle.BALANCED, "Just learned how the pieces move", depth = 1, candidates = 8, temperature = 300.0, random = 0.35),
        bot("benny", "Benny", 600, BotStyle.ATTACKER, "Charges forward, worries later", depth = 2, candidates = 6, temperature = 200.0, random = 0.20),
        bot("mira", "Mira", 900, BotStyle.POSITIONAL, "Careful, but misses tactics", depth = 3, candidates = 5, temperature = 180.0, random = 0.17),
        bot("dax", "Dax", 1200, BotStyle.ATTACKER, "Club player who loves a sacrifice", depth = 4, candidates = 5, temperature = 120.0, random = 0.10),
        bot("lena", "Lena", 1500, BotStyle.POSITIONAL, "Squeezes small advantages", depth = 6, candidates = 4, temperature = 65.0, random = 0.045),
        bot("victor", "Victor", 1800, BotStyle.BALANCED, "Strong all-rounder", depth = 6, candidates = 4, temperature = 45.0, random = 0.03),
        bot("raven", "Raven", 2100, BotStyle.ATTACKER, "Sharp tactician", depth = 7, candidates = 4, temperature = 50.0, random = 0.03),
        bot("sage", "Sage", 2400, BotStyle.POSITIONAL, "Master-level strategist", depth = 8, candidates = 4, temperature = 35.0, random = 0.015),
        bot("titan", "Titan", 3200, BotStyle.BALANCED, "Full engine strength", depth = 18, candidates = 1, temperature = 1.0, random = 0.0),
    )

    fun byId(id: String): BotProfile? = all.firstOrNull { it.id == id }

    private fun bot(
        id: String,
        name: String,
        rating: Int,
        style: BotStyle,
        tagline: String,
        depth: Int,
        candidates: Int,
        temperature: Double,
        random: Double,
    ) = BotProfile(id, name, rating, style, tagline, BotStrength(depth, candidates, temperature, random))
}
