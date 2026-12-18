package com.chesstrainer.app.feature.profile

import androidx.compose.runtime.staticCompositionLocalOf
import com.chesstrainer.app.feature.importer.UsernameMemory
import com.chesstrainer.gamestore.GameStore

/** Rating category shown on the profile, like the time controls of an online account. */
enum class RatingCategory(val label: String) {
    BOTS("Bots"),
    RAPID("Rapid"),
    BLITZ("Blitz"),
    BULLET("Bullet"),
}

/**
 * Local player profile. Ratings stay null for now (no rating system yet).
 * [gamesCount] counts saved games where the user's side is known: the play style uses those.
 */
data class UserProfile(
    val displayName: String,
    val chessComUsername: String?,
    val ratings: Map<RatingCategory, Int?>,
    val gamesCount: Int,
) {
    companion object {
        val Guest = UserProfile(
            displayName = "Player",
            chessComUsername = null,
            ratings = RatingCategory.entries.associateWith { null },
            gamesCount = 0,
        )
    }
}

val LocalProfile = staticCompositionLocalOf { UserProfile.Guest }

/** Builds the [UserProfile] from the remembered username and the saved games. Blocking: call off the main thread. */
class ProfileSource(private val usernames: UsernameMemory, private val store: GameStore) {
    fun load(): UserProfile {
        val username = usernames.username.trim().takeIf { it.isNotEmpty() }
        return UserProfile.Guest.copy(
            displayName = username ?: UserProfile.Guest.displayName,
            chessComUsername = username,
            gamesCount = store.list().count { it.info.userColor != null },
        )
    }
}
