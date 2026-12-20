package com.chesstrainer.app.data

import com.chesstrainer.core.model.Color
import com.chesstrainer.gamestore.GameInfo

/** Works out which side the player had in a saved game. */
object UserSide {

    /**
     * The side stored with the game; else the side whose name matches the player's saved
     * chess.com username (case ignored); else null.
     */
    fun of(info: GameInfo, username: String): Color? {
        info.userColor?.let { return it }
        val name = username.trim().removePrefix("@")
        if (name.isEmpty()) return null
        return when {
            info.white.equals(name, ignoreCase = true) -> Color.WHITE
            info.black.equals(name, ignoreCase = true) -> Color.BLACK
            else -> null
        }
    }
}
