package com.chesstrainer.app.feature.home

import com.chesstrainer.app.data.SavedReviews
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Move
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import com.chesstrainer.engine.EngineScore
import com.chesstrainer.gamestore.GameInfo
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.gamestore.StoredGame
import com.chesstrainer.review.OpeningBook
import com.chesstrainer.review.PositionEval
import com.chesstrainer.review.ReviewCodec
import com.chesstrainer.tutor.MomentLines
import com.chesstrainer.tutor.ScoredLine
import com.chesstrainer.tutor.TutorSession
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeStorytellerTest {

    /** White misses Nc7+, a fork of king and rook, and plays Ke2. */
    private val start = Position.fromFen("r3k3/8/8/1N6/8/8/8/4K3 w - - 0 1")
    private val game = Game.new(start).play(move("e1e2")).play(move("a8a5"))
    private val evals = listOf(
        PositionEval(EngineScore.Centipawns(500), best = move("b5c7")),
        PositionEval(EngineScore.Centipawns(300), best = move("a8a5")),
        PositionEval(EngineScore.Centipawns(-200), best = move("b5c3")),
    )
    private val fork = MomentLines(
        ply = 1,
        best = ScoredLine(listOf(move("b5c7"), move("e8d7"), move("c7a8")), EngineScore.Centipawns(500)),
        reply = ScoredLine(listOf(move("a8a5")), EngineScore.Centipawns(300)),
        threat = ScoredLine.NONE,
    )

    private val store = GameStore(Files.createTempDirectory("games").toFile())
    private val reviews = SavedReviews(store) { OpeningBook.parse(sequenceOf("eco\tname\tpgn")) }

    private fun move(uci: String) = requireNotNull(Move.parseUci(uci))

    private fun savedGame(hasTutor: Boolean): StoredGame {
        val saved = store.save(game, GameInfo("You", "Dax", Color.WHITE), "Resignation")
        store.saveReview(saved.id, ReviewCodec.encode(evals))
        return saved.copy(hasTutor = hasTutor)
    }

    private fun tell(game: StoredGame, vararg moments: MomentLines): HomeStory =
        HomeStoryteller(reviews) { TutorSession(Color.WHITE, moments.toList()) }.tell(listOf(game))

    @Test
    fun showsTheMomentTheCoachOpensWith() {
        val stored = savedGame(hasTutor = true)
        val story = tell(stored, fork)
        assertEquals(StoryAction.FindMove(stored.id), story.action)
        assertEquals(start, story.scene.position)
        assertTrue(story.scene.focus.containsAll(listOfNotNull(Square.parse("b5"), Square.parse("c7"))))
        assertEquals("You played Ke2 here. Your knight had something much better.", story.headline)
        assertEquals("Move 1, against Dax", story.caption)
    }

    @Test
    fun praisesAGameWithoutMoments() {
        val stored = savedGame(hasTutor = true)
        assertEquals(StoryAction.OpenReview(stored.id), tell(stored).action)
    }

    @Test
    fun offersToGoThroughAGameNotStudiedYet() {
        val stored = savedGame(hasTutor = false)
        val story = tell(stored, fork)
        assertEquals(StoryAction.StudyGame(stored.id), story.action)
        assertEquals(game.position, story.scene.position)
    }

    @Test
    fun welcomesANewPlayer() {
        val story = HomeStoryteller(reviews) { null }.tell(emptyList())
        assertEquals(StoryAction.Import, story.action)
        assertNull(story.caption)
    }
}
