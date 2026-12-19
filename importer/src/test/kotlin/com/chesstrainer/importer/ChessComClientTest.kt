package com.chesstrainer.importer

import com.chesstrainer.core.model.Color
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ChessComClientTest {

    private val base = ChessComClient.BASE_URL

    private fun game(url: String, endTime: Long, white: String, black: String, rules: String = "chess") = """
        {"url":"$url","end_time":$endTime,"rules":"$rules","time_class":"blitz","time_control":"180+2",
         "pgn":"[White \"$white\"]\n[Black \"$black\"]\n[Result \"0-1\"]\n[Termination \"$black won by checkmate\"]\n\n1. f3 e5 2. g4 Qh4# 0-1"}
    """.trimIndent()

    private val responses = mapOf(
        "$base/player/kaarthik/games/archives" to
            """{"archives":["$base/player/kaarthik/games/2026/11","$base/player/kaarthik/games/2026/12"]}""",
        "$base/player/kaarthik/games/2026/12" to """{"games":[${game("g1", 100, "Kaarthik", "Bob")},${game(
            "g2",
            200,
            "Bob",
            "Kaarthik",
        )},${game("v", 300, "A", "B", rules = "chess960")}]}""",
        "$base/player/kaarthik/games/2026/11" to """{"games":[${game("g0", 50, "Kaarthik", "Ann")}]}""",
    )

    private val requested = mutableListOf<String>()
    private val fetcher = HttpFetcher { url ->
        requested += url
        responses[url]?.let { HttpResponse(200, it) } ?: HttpResponse(404, """{"message":"not found"}""")
    }

    @Test
    fun readsNewestMonthsFirstAndStopsAtLimit() {
        val games = ChessComClient(fetcher).recentGames("  Kaarthik ", limit = 2)
        assertEquals(listOf("g2", "g1"), games.map { it.info.sourceId })
        assertEquals(Color.BLACK, games[0].info.userColor)
        assertEquals(200_000L, games[0].playedAtMillis)
        assertEquals("180+2", games[0].info.timeControl)
        assertEquals(2, requested.size) // the older month was never fetched
    }

    @Test
    fun goesBackToOlderMonthsWhenNeeded() {
        val games = ChessComClient(fetcher).recentGames("kaarthik", limit = 10)
        assertEquals(listOf("g2", "g1", "g0"), games.map { it.info.sourceId })
    }

    @Test
    fun explainsCommonFailures() {
        val missing = assertFailsWith<ImportException> { ChessComClient(fetcher).recentGames("nobody", 5) }
        assertTrue(missing.message!!.contains("No chess.com player"))

        assertFailsWith<ImportException> { ChessComClient(fetcher).recentGames("bad name!", 5) }

        val offline = ChessComClient(HttpFetcher { throw java.net.UnknownHostException("down") })
        assertTrue(assertFailsWith<ImportException> { offline.recentGames("kaarthik", 5) }.message!!.contains("online"))

        val busy = ChessComClient(HttpFetcher { HttpResponse(429, "") })
        assertTrue(assertFailsWith<ImportException> { busy.recentGames("kaarthik", 5) }.message!!.contains("busy"))
    }

    @Test
    fun acceptsProfileLinksAndAtNames() {
        assertEquals("kaarthik", ChessComClient.usernameFrom("https://www.chess.com/member/Kaarthik"))
        assertEquals("kaarthik", ChessComClient.usernameFrom("chess.com/member/kaarthik/"))
        assertEquals("kaarthik", ChessComClient.usernameFrom("https://www.chess.com/stats/live/blitz/Kaarthik?x=1"))
        assertEquals("kaarthik", ChessComClient.usernameFrom(" @Kaarthik "))
        val games = ChessComClient(fetcher).recentGames("https://www.chess.com/member/Kaarthik", limit = 1)
        assertEquals(1, games.size)
    }

    @Test
    fun namesTheConnectionProblem() {
        val timeout = ChessComClient(HttpFetcher { throw java.net.SocketTimeoutException("slow") })
        assertTrue(
            assertFailsWith<ImportException> { timeout.recentGames("kaarthik", 1) }.message!!.contains("too long"),
        )
    }

    @Test
    fun refusesArchiveLinksOffTheApi() {
        val sneaky = ChessComClient(
            HttpFetcher { url ->
                if (url.endsWith("archives")) {
                    HttpResponse(200, """{"archives":["https://example.com/x"]}""")
                } else {
                    HttpResponse(
                        200,
                        "{}",
                    )
                }
            },
        )
        assertFailsWith<ImportException> { sneaky.recentGames("kaarthik", 5) }
    }
}
