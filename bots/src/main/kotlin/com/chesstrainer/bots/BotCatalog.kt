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

    // BotProfile(id, name, rating, style, tagline, BotStrength(depth, candidates, temperatureCp, randomMoveChance))
    val all: List<BotProfile> = listOf(
        BotProfile(
            "sprout",
            "Sprout",
            250,
            BotStyle.BALANCED,
            "Just learned how the pieces move",
            BotStrength(1, 8, 300.0, 0.35),
        ),
        BotProfile(
            "benny",
            "Benny",
            600,
            BotStyle.ATTACKER,
            "Charges forward, worries later",
            BotStrength(2, 6, 200.0, 0.20),
        ),
        BotProfile(
            "mira",
            "Mira",
            900,
            BotStyle.POSITIONAL,
            "Careful, but misses tactics",
            BotStrength(3, 5, 180.0, 0.17),
        ),
        BotProfile(
            "dax",
            "Dax",
            1200,
            BotStyle.ATTACKER,
            "Club player who loves a sacrifice",
            BotStrength(4, 5, 120.0, 0.10),
        ),
        BotProfile(
            "lena",
            "Lena",
            1500,
            BotStyle.POSITIONAL,
            "Squeezes small advantages",
            BotStrength(6, 4, 65.0, 0.045),
        ),
        BotProfile("victor", "Victor", 1800, BotStyle.BALANCED, "Strong all-rounder", BotStrength(6, 4, 45.0, 0.03)),
        BotProfile("raven", "Raven", 2100, BotStyle.ATTACKER, "Sharp tactician", BotStrength(7, 4, 50.0, 0.03)),
        BotProfile("sage", "Sage", 2400, BotStyle.POSITIONAL, "Master-level strategist", BotStrength(8, 4, 35.0, 0.015)),
        BotProfile("titan", "Titan", 3200, BotStyle.BALANCED, "Full engine strength", BotStrength(18, 1, 1.0, 0.0)),
    )

    fun byId(id: String): BotProfile? = all.firstOrNull { it.id == id }
}
