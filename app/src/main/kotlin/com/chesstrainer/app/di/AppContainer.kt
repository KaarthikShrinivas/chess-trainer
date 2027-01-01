package com.chesstrainer.app.di

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import com.chesstrainer.app.BuildConfig
import com.chesstrainer.app.data.BackgroundGate
import com.chesstrainer.app.data.GatedEngine
import com.chesstrainer.app.data.JobJournal
import com.chesstrainer.app.data.ReviewQueue
import com.chesstrainer.app.data.SavedReviews
import com.chesstrainer.app.data.TutorQueue
import com.chesstrainer.app.engine.EngineFactory
import com.chesstrainer.app.engine.StockfishInstaller
import com.chesstrainer.app.feature.games.FinishedGameSaver
import com.chesstrainer.app.feature.home.HomeStoryteller
import com.chesstrainer.app.feature.importer.ImportSettings
import com.chesstrainer.app.feature.learn.LessonProgress
import com.chesstrainer.app.settings.AppearanceSettings
import com.chesstrainer.app.settings.TutorSettings
import com.chesstrainer.app.sound.SoundPlayer
import com.chesstrainer.app.sound.SoundPoolPlayer
import com.chesstrainer.app.sound.SoundSettings
import com.chesstrainer.bots.BotPlayer
import com.chesstrainer.engine.ChessEngine
import com.chesstrainer.gamestore.GameStore
import com.chesstrainer.importer.ChessComClient
import com.chesstrainer.importer.UrlConnectionFetcher
import com.chesstrainer.review.AnalysisSettings
import com.chesstrainer.review.GameAnalyzer
import com.chesstrainer.review.OpeningBook
import com.chesstrainer.tutor.TutorAnalyzer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Manual dependency container: one instance per app process.
 * The engine is shared because starting Stockfish and loading its network is expensive.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val engineDelegate = lazy {
        EngineFactory.create(
            appContext,
            StockfishInstaller(appContext, BuildConfig.STOCKFISH_NET, BuildConfig.STOCKFISH_NET_BYTES),
        )
    }
    val engine: ChessEngine by engineDelegate

    /** Lives as long as the process: engine housekeeping and background game reviews. */
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val botPlayer: BotPlayer by lazy { BotPlayer(engine) }

    /** Newest saved games and their reviews, in app storage. */
    val gameStore: GameStore by lazy { GameStore(File(appContext.filesDir, GAMES_DIRECTORY)) }

    /** Loads the opening names on first use; access it off the main thread. */
    val openingBook: OpeningBook by lazy { OpeningBook.loadBundled() }

    /** Paused while a bot game is being played, so background reviews never slow the bot down. */
    val backgroundGate = BackgroundGate()

    /** The shared engine as background work sees it: it waits while [backgroundGate] is held. */
    private val backgroundEngine: ChessEngine by lazy { GatedEngine(engine, backgroundGate) }

    val gameAnalyzer: GameAnalyzer by lazy { GameAnalyzer(backgroundEngine) }

    /** Engine lines that explain the key moments of a game, for the post-game tutor. */
    val tutorAnalyzer: TutorAnalyzer by lazy { TutorAnalyzer(backgroundEngine) }

    /** Faster, shallower analysis for reviewing many games at once (play style profile). */
    val quickAnalyzer: GameAnalyzer by lazy { GameAnalyzer(engine, QUICK_ANALYSIS) }

    /** Which lessons the user finished. */
    val lessonProgress: LessonProgress by lazy { LessonProgress(appContext) }

    val savedReviews: SavedReviews by lazy { SavedReviews(gameStore) { openingBook } }

    /** Game reviews that keep running after the review screen is closed. */
    val reviewQueue: ReviewQueue by lazy {
        ReviewQueue(gameStore, savedReviews, gameAnalyzer, backgroundScope, journal(REVIEW_JOURNAL))
    }

    /** Post-game tutor sessions prepared in the background, after the game's review. */
    val tutorQueue: TutorQueue by lazy {
        TutorQueue(gameStore, savedReviews, reviewQueue, tutorAnalyzer, backgroundScope, journal(TUTOR_JOURNAL))
    }

    /** Continues reviews and tutor sessions that were unfinished when Android last closed the app. */
    fun resumeBackgroundWork() {
        backgroundScope.launch {
            runCatching {
                reviewQueue.resumeUnfinished()
                tutorQueue.resumeUnfinished()
            }.onFailure { Log.w(TAG, "Could not resume background work", it) }
        }
    }

    private fun journal(name: String) = JobJournal(File(appContext.filesDir, name))

    val gameSaver: FinishedGameSaver = FinishedGameSaver { game, info, termination ->
        withContext(Dispatchers.IO) {
            runCatching { gameStore.save(game, info, termination).id }
                .onFailure { Log.w(TAG, "Could not save game", it) }
                .getOrNull()
        }
    }

    /** Deletes a saved game and its review; failures are logged, not thrown. */
    val removeSavedGame: suspend (String) -> Unit = { id ->
        withContext(Dispatchers.IO) {
            runCatching { gameStore.delete(id) }.onFailure { Log.w(TAG, "Could not delete game", it) }
        }
    }

    /** chess.com public API client; requests run one at a time, as the API asks. */
    val chessComClient: ChessComClient by lazy {
        ChessComClient(
            UrlConnectionFetcher(userAgent = "ChessTrainer/${BuildConfig.VERSION_NAME} (open-source Android app)"),
        )
    }

    val importSettings: ImportSettings by lazy { ImportSettings(appContext) }

    /** Chooses what Home opens with from the saved games. */
    val homeStoryteller: HomeStoryteller by lazy { HomeStoryteller(savedReviews, tutorQueue::saved) }

    val soundSettings: SoundSettings by lazy { SoundSettings(appContext) }

    val appearanceSettings: AppearanceSettings by lazy { AppearanceSettings(appContext) }

    val tutorSettings: TutorSettings by lazy { TutorSettings(appContext) }

    val soundPlayer: SoundPlayer by lazy { SoundPoolPlayer(appContext, soundSettings) }

    /** Stops Stockfish (about 100 MB network plus hash) unless it is searching. Never starts it. */
    fun releaseEngineIfIdle() {
        if (!engineDelegate.isInitialized()) return
        backgroundScope.launch {
            runCatching { engine.releaseIfIdle() }
                .onSuccess { released -> if (released) Log.i(TAG, "Engine released to free memory") }
                .onFailure { Log.w(TAG, "Could not release engine", it) }
        }
    }

    private companion object {
        const val TAG = "AppContainer"
        const val GAMES_DIRECTORY = "games"
        const val REVIEW_JOURNAL = "review-jobs.txt"
        const val TUTOR_JOURNAL = "tutor-jobs.txt"
        val QUICK_ANALYSIS = AnalysisSettings(depth = 12, maxMillisPerPosition = 300)
    }
}
