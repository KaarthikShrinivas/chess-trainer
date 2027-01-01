package com.chesstrainer.app.feature.home

import com.chesstrainer.app.data.SavedReviews
import com.chesstrainer.app.feature.games.opponentName
import com.chesstrainer.app.feature.games.resultTitle
import com.chesstrainer.app.ui.components.BoardScene
import com.chesstrainer.core.game.Game
import com.chesstrainer.core.model.Color
import com.chesstrainer.core.model.Square
import com.chesstrainer.core.position.Position
import com.chesstrainer.gamestore.StoredGame
import com.chesstrainer.tutor.CoachScript
import com.chesstrainer.tutor.TutorBuilder
import com.chesstrainer.tutor.TutorMoment
import com.chesstrainer.tutor.TutorSession

/** What Home opens with: a position from the user's last game and what the coach says about it. */
data class HomeStory(
    val scene: BoardScene,
    val headline: String,
    /** Which game this is from; null before the first game. */
    val caption: String?,
    val action: StoryAction,
    /** The lesson that teaches what this moment missed; null when there is none. */
    val lessonId: String? = null,
) {
    companion object {
        /** Before the first game: the user's side of the start position. */
        val Welcome = HomeStory(
            scene = BoardScene(Position.START, setOf(Square.of(file = 4, rank = 1))),
            headline = "Play a game. Afterwards we'll go through it together.",
            caption = null,
            action = StoryAction.Import,
        )
    }
}

/** Where the link under the headline leads. */
sealed interface StoryAction {
    val label: String

    /** Opens the coach at the moment shown. */
    data class FindMove(val gameId: String) : StoryAction {
        override val label = "Find the move"
    }

    /** Opens the coach for a game not studied yet. */
    data class StudyGame(val gameId: String) : StoryAction {
        override val label = "Go through it"
    }

    data class OpenReview(val gameId: String) : StoryAction {
        override val label = "See the review"
    }

    data object Import : StoryAction {
        override val label = "Import your games"
    }
}

/** Picks the [HomeStory] for the saved games. Blocking disk work: call off the main thread. */
class HomeStoryteller(private val reviews: SavedReviews, private val savedSession: (gameId: String) -> TutorSession?) {

    /** The story of the newest game in [games] (newest first). */
    fun tell(games: List<StoredGame>): HomeStory {
        val latest = games.firstOrNull() ?: return HomeStory.Welcome
        val game = reviews.gameOf(latest) ?: return HomeStory.Welcome
        val session = if (latest.hasTutor) savedSession(latest.id) else null
        val review = session?.let { reviews.savedReview(latest.id, game) }
        if (session == null || review == null) return resultStory(latest, game)
        val moment = TutorBuilder.build(game, review, session.moments).firstOrNull() ?: return cleanStory(latest, game)
        return momentStory(latest, moment, session.userColor)
    }

    private fun momentStory(stored: StoredGame, moment: TutorMoment, userColor: Color): HomeStory {
        val best = moment.bestMove
        val piece = moment.before.pieceAt(best.from)?.type?.name?.lowercase() ?: "piece"
        val played = if (moment.before.isCastling(moment.review.move)) "castled" else "played ${moment.review.san}"
        // The pieces the best move hits belong in the picture, but only if they are close by.
        val targets = moment.missed.targets.takeIf { moment.missed.moveIndex == 0 }.orEmpty()
        return HomeStory(
            scene = BoardScene(moment.before, setOf(best.from, best.to) + targets, userColor),
            headline = "You $played here. Your $piece had something much better.",
            caption = "Move ${moment.before.fullmoveNumber}, against ${stored.info.opponentName(userColor)}",
            action = StoryAction.FindMove(stored.id),
            lessonId = CoachScript.notesFor(moment).guide.lessonId,
        )
    }

    private fun cleanStory(stored: StoredGame, game: Game) = HomeStory(
        scene = finalScene(stored, game),
        headline = "No big mistakes in your last game. Well played.",
        caption = stored.resultTitle(),
        action = StoryAction.OpenReview(stored.id),
    )

    private fun resultStory(stored: StoredGame, game: Game) = HomeStory(
        scene = finalScene(stored, game),
        headline = "This is how your last game ended. Shall we see where it was decided?",
        caption = stored.resultTitle(),
        action = StoryAction.StudyGame(stored.id),
    )

    /** The end of the game, around the last move and the king it was played against. */
    private fun finalScene(stored: StoredGame, game: Game): BoardScene {
        val last = game.moves.lastOrNull()
        val king = game.position.kingSquare(game.position.sideToMove)
        return BoardScene(
            game.position,
            setOfNotNull(last?.to, king),
            stored.info.userColor ?: Color.WHITE,
        )
    }
}
