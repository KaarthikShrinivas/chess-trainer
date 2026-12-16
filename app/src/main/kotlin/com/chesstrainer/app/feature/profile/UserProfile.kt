package com.chesstrainer.app.feature.profile

import androidx.compose.runtime.staticCompositionLocalOf

/** Rating category shown on the profile, like the time controls of an online account. */
enum class RatingCategory(val label: String) {
    BOTS("Bots"),
    RAPID("Rapid"),
    BLITZ("Blitz"),
    BULLET("Bullet"),
}

/**
 * Local player profile. Ratings stay null until games are played or imported;
 * this will be backed by the database in the import phase.
 */
data class UserProfile(
    val displayName: String,
    val chessComUsername: String?,
    val ratings: Map<RatingCategory, Int?>,
    val gamesCount: Int,
) {
    companion object {
        const val GAMES_FOR_STYLE_PROFILE = 20

        val Guest = UserProfile(
            displayName = "Player",
            chessComUsername = null,
            ratings = RatingCategory.entries.associateWith { null },
            gamesCount = 0,
        )
    }
}

val LocalProfile = staticCompositionLocalOf { UserProfile.Guest }
