package com.chesstrainer.app.navigation

import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector

/** Navigation routes. */
object Routes {
    const val HOME = "home"
    const val PLAY = "play"
    const val LEARN = "learn"
    const val MORE = "more"
    const val PROFILE = "profile"
    const val BOARD = "board"
    const val ABOUT = "about"
    const val BOTS = "bots"

    const val GAMES = "games"
    const val IMPORT = "import"
    const val STYLE = "style"
    const val ARG_GAME_ID = "gameId"
    const val REVIEW = "review/{$ARG_GAME_ID}"

    fun review(gameId: String): String = "review/${Uri.encode(gameId)}"

    const val ARG_BOT_ID = "botId"
    const val ARG_COLOR = "color"
    const val ARG_TIME = "time"
    const val BOT_GAME = "botgame/{$ARG_BOT_ID}/{$ARG_COLOR}/{$ARG_TIME}"

    /** Route value for an untimed game. */
    const val UNTIMED = "none"

    fun botGame(botId: String, userColor: String, timeControlId: String?): String =
        "botgame/$botId/$userColor/${Uri.encode(timeControlId ?: UNTIMED)}"
}

/** Tabs in the bottom menu, in display order. */
enum class TopLevelTab(val route: String, val label: String, val icon: ImageVector) {
    HOME(Routes.HOME, "Home", Icons.Filled.Home),
    PLAY(Routes.PLAY, "Play", Icons.Filled.PlayArrow),
    LEARN(Routes.LEARN, "Learn", Icons.Filled.Star),
    MORE(Routes.MORE, "More", Icons.Filled.Menu),
    ;

    companion object {
        fun isTopLevel(route: String?): Boolean = entries.any { it.route == route }
    }
}
