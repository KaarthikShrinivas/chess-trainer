package com.chesstrainer.app.di

import android.content.Context
import android.os.storage.StorageManager
import android.util.Log
import com.chesstrainer.app.BuildConfig
import com.chesstrainer.app.ai.AiCoach
import com.chesstrainer.app.ai.AiCoachSettings
import com.chesstrainer.app.ai.CoachModelFiles
import com.chesstrainer.app.ai.CoachModelManager
import com.chesstrainer.app.ai.CoachModelSpec
import com.chesstrainer.app.ai.CoachModels
import com.chesstrainer.app.ai.CoachNoteCache
import com.chesstrainer.app.ai.LiteRtTextModel
import com.chesstrainer.app.ai.ModelDownloader
import com.chesstrainer.app.data.BackgroundGate
import com.chesstrainer.app.data.GatedEngine
import com.chesstrainer.app.data.JobJournal
import com.chesstrainer.app.data.ReviewQueue
import com.chesstrainer.app.data.SavedReviews
import com.chesstrainer.app.data.TutorQueue
import com.chesstrainer.app.engine.EngineFactory
import com.chesstrainer.app.engine.StockfishInstaller
import com.chesstrainer.app.feature.games.FinishedGameSaver
import com.chesstrainer.app.feature.importer.ImportSettings
import com.chesstrainer.app.feature.learn.LessonProgress
import com.chesstrainer.app.feature.profile.ProfileSource
import com.chesstrainer.app.settings.AppearanceSettings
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

    val profileSource: ProfileSource by lazy { ProfileSource(importSettings, gameStore) }

    val soundSettings: SoundSettings by lazy { SoundSettings(appContext) }

    val appearanceSettings: AppearanceSettings by lazy { AppearanceSettings(appContext) }

    val soundPlayer: SoundPlayer by lazy { SoundPoolPlayer(appContext, soundSettings) }

    // ---- AI coach ---------------------------------------------------------------------------------

    val aiCoachSettings: AiCoachSettings by lazy { AiCoachSettings(appContext) }

    private val aiCoachDelegate = lazy {
        AiCoach(
            availability = { activeCoachModel() },
            modelFile = { coachModels.modelFile(it) },
            loader = LiteRtTextModel.Loader(File(appContext.cacheDir, AI_CACHE_DIRECTORY)),
            cache = CoachNoteCache(File(appContext.filesDir, AI_NOTES_DIRECTORY)),
        )
    }

    /** Explains tutor moments with the downloaded on-device model; the tutor's templates when it can't. */
    val aiCoach: AiCoach by aiCoachDelegate

    /** Downloads and deletes the coach's models (kept out of backups: they are large and can be downloaded again). */
    val coachModels: CoachModelManager by lazy {
        CoachModelManager(
            files = CoachModelFiles(File(appContext.noBackupFilesDir, AI_MODEL_DIRECTORY), ::allocatableBytes),
            downloader = ModelDownloader(),
            scope = backgroundScope,
            onInstalled = { spec -> if (activeCoachModel() == null) aiCoachSettings.setModel(spec.id) },
            onDeleted = { spec ->
                releaseAiCoach()
                if (aiCoachSettings.modelId.value == spec.id) aiCoachSettings.setModel(null)
            },
        )
    }

    /** Space the app may still use where [directory] lives, counting cache Android can clear for it. */
    private fun allocatableBytes(directory: File): Long {
        val storage = appContext.getSystemService(StorageManager::class.java) ?: return 0L
        return runCatching { storage.getAllocatableBytes(storage.getUuidForPath(directory)) }
            .onFailure { Log.w(TAG, "Could not read free space", it) }
            .getOrDefault(0L)
    }

    private fun activeCoachModel(): CoachModelSpec? {
        if (!aiCoachSettings.enabled.value) return null
        return CoachModels.byId(aiCoachSettings.modelId.value)?.takeIf { coachModels.isInstalled(it) }
    }

    /** Frees the coach's model (up to 1 GB of memory) unless it is writing; it loads again when needed. */
    fun releaseAiCoach() {
        if (aiCoachDelegate.isInitialized()) aiCoach.releaseSoon()
    }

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
        const val AI_MODEL_DIRECTORY = "coach-models"
        const val AI_CACHE_DIRECTORY = "coach-model-cache"
        const val AI_NOTES_DIRECTORY = "coach-notes"
        val QUICK_ANALYSIS = AnalysisSettings(depth = 12, maxMillisPerPosition = 300)
    }
}
