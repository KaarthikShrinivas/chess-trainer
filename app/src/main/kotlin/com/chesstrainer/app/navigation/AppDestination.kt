package com.chesstrainer.app.navigation

import android.net.Uri

/** Navigation routes. */
object Routes {
    const val HOME = "home"
    const val PLAY = "play"
    const val LEARN = "learn"
    const val YOU = "you"
    const val SETTINGS = "settings"
    const val BOARD = "board"
    const val ABOUT = "about"

    const val GAMES = "games"
    const val IMPORT = "import"
    const val STYLE = "style"
    const val ARG_GAME_ID = "gameId"
    const val REVIEW = "review/{$ARG_GAME_ID}"

    fun review(gameId: String): String = "review/${Uri.encode(gameId)}"

    const val TUTOR = "tutor/{$ARG_GAME_ID}"

    fun tutor(gameId: String): String = "tutor/${Uri.encode(gameId)}"

    const val ARG_MOMENT = "moment"
    const val TRAINING = "training/{$ARG_GAME_ID}/{$ARG_MOMENT}"

    fun training(gameId: String, momentIndex: Int): String = "training/${Uri.encode(gameId)}/$momentIndex"

    const val ARG_LESSON_ID = "lessonId"
    const val LESSON = "lesson/{$ARG_LESSON_ID}"

    fun lesson(lessonId: String): String = "lesson/${Uri.encode(lessonId)}"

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
enum class TopLevelTab(val route: String, val label: String) {
    HOME(Routes.HOME, "Home"),
    PLAY(Routes.PLAY, "Play"),
    LEARN(Routes.LEARN, "Learn"),
    YOU(Routes.YOU, "You"),
    ;

    companion object {
        fun isTopLevel(route: String?): Boolean = entries.any { it.route == route }
    }
}
