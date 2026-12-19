package com.chesstrainer.bots

/** How a bot prefers to play when several moves are close in value. */
enum class BotStyle(val label: String, val description: String) {
    BALANCED("Balanced", "Plays the position as it comes"),
    ATTACKER("Attacker", "Loves checks, captures and king hunts"),
    POSITIONAL("Positional", "Prefers quiet, solid improving moves"),
}

/** Skill band used to group bots in the picker. */
enum class BotTier(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced"),
    MASTER("Master"),
}

/**
 * A bot opponent. [rating] is the strength [strength] was tuned to, measured against Stockfish's
 * own Elo-limited levels (see [BotCatalog]); human ratings on other sites may differ.
 */
data class BotProfile(
    val id: String,
    val name: String,
    val rating: Int,
    val style: BotStyle,
    val tagline: String,
    /** Engine settings that play at [rating]. */
    val strength: BotStrength,
) {
    init {
        require(id.isNotBlank()) { "Bot id must not be blank" }
        require(rating in MIN_RATING..MAX_RATING) { "Bot rating out of range: $rating" }
    }

    val tier: BotTier
        get() = when {
            rating < INTERMEDIATE_FROM -> BotTier.BEGINNER
            rating < ADVANCED_FROM -> BotTier.INTERMEDIATE
            rating < MASTER_FROM -> BotTier.ADVANCED
            else -> BotTier.MASTER
        }

    companion object {
        const val MIN_RATING = 100
        const val MAX_RATING = 3200
        private const val INTERMEDIATE_FROM = 1000
        private const val ADVANCED_FROM = 1600
        private const val MASTER_FROM = 2200
    }
}
