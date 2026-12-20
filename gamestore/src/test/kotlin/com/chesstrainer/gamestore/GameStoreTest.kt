package com.chesstrainer.gamestore

import com.chesstrainer.core.game.Game
import com.chesstrainer.core.game.GameResult
import com.chesstrainer.core.model.Color
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameStoreTest {

    private val dir = Files.createTempDirectory("store").toFile()
    private var now = 1_000L
    private val info = GameInfo(white = "You", black = "Dax", userColor = Color.WHITE, timeControl = "180+2")

    private fun store(capacity: Int = 3) = GameStore(dir, capacity) { now++ }

    private fun scholarsMate(): Game =
        listOf("e4", "e5", "Bc4", "Nc6", "Qh5", "Nf6", "Qxf7#").fold(Game.new()) { g, san -> g.playSan(san)!! }

    @Test
    fun savesAndLoadsWithDetails() {
        val store = store()
        val saved = store.save(scholarsMate(), info, "Checkmate")
        val loaded = store.load(saved.id)!!
        assertEquals(info, loaded.info)
        assertEquals(GameResult.WHITE_WINS, loaded.result)
        assertEquals("Checkmate", loaded.termination)
        assertTrue(loaded.pgn.contains("Qxf7#"))
    }

    @Test
    fun cachedListFollowsEveryWrite() {
        val store = store()
        val game = store.save(Game.new(), info, "Abandoned")
        assertFalse(store.list().single().hasReview)

        store.saveReview(game.id, "review-data")
        assertTrue(store.list().single().hasReview)

        store.delete(game.id)
        assertTrue(store.list().isEmpty())
    }

    @Test
    fun keepsOnlyNewestGamesAndDeletesTheirReviews() {
        val store = store(capacity = 3)
        val first = store.save(Game.new(), info, "Abandoned")
        store.saveReview(first.id, "review-data")
        store.saveTutor(first.id, "tutor-data")
        repeat(3) { store.save(Game.new(), info, "Abandoned") }

        val ids = store.list().map { it.id }
        assertEquals(3, ids.size)
        assertFalse(first.id in ids)
        assertNull(store.loadReview(first.id))
        assertNull(store.loadTutor(first.id))
        assertEquals(ids.sortedDescending(), ids) // newest first
        assertEquals(3, dir.listFiles()!!.size) // no stray review or temp files
    }

    @Test
    fun importKeepsNewestByPlayTimeAndSkipsDuplicates() {
        val store = store(capacity = 3)
        fun imported(source: String, playedAt: Long) =
            ImportedGame(Game.new(), info.copy(sourceId = source), "Abandoned", playedAt)

        val first = store.saveAll(listOf(imported("a", 10), imported("b", 30), imported("c", 20)))
        assertEquals(ImportOutcome(added = 3, alreadySaved = 0, tooOld = 0), first)
        assertEquals(listOf("b", "c", "a"), store.list().map { it.info.sourceId }) // newest played first

        val second = store.saveAll(listOf(imported("b", 30), imported("d", 40), imported("old", 1)))
        assertEquals(ImportOutcome(added = 1, alreadySaved = 1, tooOld = 1), second)
        assertEquals(listOf("d", "b", "c"), store.list().map { it.info.sourceId })
    }

    @Test
    fun saveRemovesTempFilesLeftByACrash() {
        dir.mkdirs()
        File(dir, "000000000000001-00.pgn.tmp").writeText("half written")
        store().save(Game.new(), info, "Abandoned")
        assertTrue(dir.listFiles()!!.none { it.name.endsWith(".tmp") })
    }

    @Test
    fun reviewOnlyForExistingGameAndRejectsBadIds() {
        val store = store()
        val saved = store.save(Game.new(), info, "Abandoned")
        assertTrue(store.saveReview(saved.id, "data"))
        assertEquals("data", store.loadReview(saved.id))
        assertTrue(store.load(saved.id)!!.hasReview)
        assertFalse(store.saveReview("000000000000001-00", "x"))
        assertNull(store.load("../secret"))
        assertTrue(store.saveTutor(saved.id, "tutor"))
        assertEquals("tutor", store.loadTutor(saved.id))
        assertTrue(store.load(saved.id)!!.hasTutor)
        assertFalse(store.saveTutor("../secret", "x"))
        store.delete(saved.id)
        assertTrue(store.list().isEmpty())
        assertTrue(dir.listFiles()!!.isEmpty(), "Review and tutor files go with the game")
    }
}
