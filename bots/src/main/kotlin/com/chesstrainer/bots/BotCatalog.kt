package com.chesstrainer.bots

/** The built-in bots, weakest first. Names and personalities are original to this app. */
object BotCatalog {

    val all: List<BotProfile> = listOf(
        BotProfile("sprout", "Sprout", 250, BotStyle.BALANCED, "Just learned how the pieces move"),
        BotProfile("benny", "Benny", 600, BotStyle.ATTACKER, "Charges forward, worries later"),
        BotProfile("mira", "Mira", 900, BotStyle.POSITIONAL, "Careful, but misses tactics"),
        BotProfile("dax", "Dax", 1200, BotStyle.ATTACKER, "Club player who loves a sacrifice"),
        BotProfile("lena", "Lena", 1500, BotStyle.POSITIONAL, "Squeezes small advantages"),
        BotProfile("victor", "Victor", 1800, BotStyle.BALANCED, "Strong all-rounder"),
        BotProfile("raven", "Raven", 2100, BotStyle.ATTACKER, "Sharp tactician"),
        BotProfile("sage", "Sage", 2400, BotStyle.POSITIONAL, "Master-level strategist"),
        BotProfile("titan", "Titan", 3000, BotStyle.BALANCED, "Full engine strength"),
    )

    fun byId(id: String): BotProfile? = all.firstOrNull { it.id == id }
}
