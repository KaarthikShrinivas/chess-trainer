package com.chesstrainer.importer

import kotlin.test.Test
import kotlin.test.assertTrue

/** Real chess.com API check; runs only when CHESSCOM_LIVE_USER is set (needs network). */
class ChessComLiveTest {
    @Test
    fun importsRecentGamesOfARealAccount() {
        val user = System.getenv("CHESSCOM_LIVE_USER") ?: return
        val client = ChessComClient(UrlConnectionFetcher(userAgent = "ChessTrainer/test (open-source Android app)"))
        val games = client.recentGames(user, limit = 30)
        println(
            "LIVE: ${games.size} games; first: ${games.firstOrNull()?.let {
                "${it.info.white} v ${it.info.black} ${it.info.timeControl} ${it.termination} side=${it.info.userColor} moves=${it.game.ply}"
            }}",
        )
        assertTrue(games.isNotEmpty())
        assertTrue(games.all { it.info.userColor != null && it.info.sourceId != null })
    }
}
