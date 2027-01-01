package com.chesstrainer.app.navigation

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.chesstrainer.app.di.LocalAppContainer
import com.chesstrainer.app.feature.botgame.BotGameScreen
import com.chesstrainer.app.feature.botgame.BotGameViewModel
import com.chesstrainer.app.feature.bots.BotPickerScreen
import com.chesstrainer.app.feature.bots.BotRecord
import com.chesstrainer.app.feature.game.PostGameLinks
import com.chesstrainer.app.feature.home.HomeActions
import com.chesstrainer.app.feature.home.HomeScreen
import com.chesstrainer.app.feature.home.HomeViewModel
import com.chesstrainer.app.feature.home.StoryAction
import com.chesstrainer.app.feature.importer.DocumentTextReader
import com.chesstrainer.app.feature.importer.ImportScreen
import com.chesstrainer.app.feature.importer.ImportViewModel
import com.chesstrainer.app.feature.learn.LessonProgressStore
import com.chesstrainer.app.feature.lesson.LessonActions
import com.chesstrainer.app.feature.lesson.LessonScreen
import com.chesstrainer.app.feature.lesson.LessonViewModel
import com.chesstrainer.app.feature.review.ReviewScreen
import com.chesstrainer.app.feature.review.ReviewViewModel
import com.chesstrainer.app.feature.settings.SettingsScreen
import com.chesstrainer.app.feature.settings.SettingsState
import com.chesstrainer.app.feature.style.PlayStyleViewModel
import com.chesstrainer.app.feature.training.TrainingStatusScreen
import com.chesstrainer.app.feature.training.TrainingUiState
import com.chesstrainer.app.feature.training.TrainingViewModel
import com.chesstrainer.app.feature.tutor.TutorActions
import com.chesstrainer.app.feature.tutor.TutorModeSetting
import com.chesstrainer.app.feature.tutor.TutorScreen
import com.chesstrainer.app.feature.tutor.TutorViewModel
import com.chesstrainer.app.feature.you.YouActions
import com.chesstrainer.app.feature.you.YouScreen
import com.chesstrainer.bots.BotCatalog
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.model.Color
import com.chesstrainer.gamestore.StoredGame
import com.chesstrainer.lessons.LessonCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Screen entry points: each resolves its arguments and dependencies, then shows its screen.

/** The Play tab, set up like the last bot game. Nothing shows until that game is read, so the choice never jumps. */
@Composable
internal fun PlayRoute(onPlay: (botId: String, userColor: Color, timeControl: TimeControl?) -> Unit) {
    val store = LocalAppContainer.current.gameStore
    val games by produceState<List<StoredGame>?>(null) {
        value = withContext(Dispatchers.IO) { runCatching { store.list() }.getOrDefault(emptyList()) }
    }
    games?.let { BotPickerScreen(last = BotRecord.latest(it), onPlay = onPlay) }
}

@Composable
internal fun playStyleViewModel(): PlayStyleViewModel {
    val container = LocalAppContainer.current
    return viewModel(
        factory = PlayStyleViewModel.factory(
            container.gameStore,
            container.savedReviews,
            container.quickAnalyzer,
        ) { container.openingBook },
    )
}

@Composable
internal fun YouRoute(navController: NavHostController) {
    val container = LocalAppContainer.current
    val viewModel = playStyleViewModel()
    val style by viewModel.state.collectAsStateWithLifecycle()
    // Refreshed each time the tab shows, so new games count at once.
    LaunchedEffect(Unit) { viewModel.refresh() }
    YouScreen(
        style = style,
        chessComName = container.importSettings.username.trim().ifEmpty { null },
        actions = remember(navController) {
            YouActions(
                openStyle = { navController.navigate(Routes.STYLE) },
                openGames = { navController.navigate(Routes.GAMES) },
                openImport = { navController.navigate(Routes.IMPORT) },
                openBoard = { navController.navigate(Routes.BOARD) },
                openSettings = { navController.navigate(Routes.SETTINGS) },
            )
        },
    )
}

@Composable
internal fun SettingsRoute(navController: NavHostController) {
    val container = LocalAppContainer.current
    val sound = container.soundSettings
    val appearance = container.appearanceSettings
    val soundsEnabled by sound.enabled.collectAsStateWithLifecycle()
    val haptics by appearance.haptics.collectAsStateWithLifecycle()
    val themeMode by appearance.themeMode.collectAsStateWithLifecycle()
    val boardTheme by appearance.boardTheme.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = SettingsState(
            soundsEnabled = soundsEnabled,
            onSoundsChanged = sound::setEnabled,
            hapticsEnabled = haptics,
            onHapticsChanged = appearance::setHaptics,
            themeMode = themeMode,
            onThemeMode = appearance::setThemeMode,
            boardTheme = boardTheme,
            onBoardTheme = appearance::setBoardTheme,
        ),
        onBack = navController::popBackStack,
        onOpenAbout = { navController.navigate(Routes.ABOUT) },
    )
}

@Composable
internal fun HomeRoute(navController: NavHostController) {
    val container = LocalAppContainer.current
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(container.gameStore, container.homeStoryteller),
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val completed by container.lessonProgress.completed.collectAsStateWithLifecycle()
    // Refreshed each time Home shows, so a finished or imported game appears at once.
    LaunchedEffect(Unit) { viewModel.refresh() }
    val actions = remember(navController) {
        HomeActions(
            onStory = { navController.navigate(routeOf(it)) },
            onPlayAgain = { last ->
                navController.navigate(Routes.botGame(last.bot.id, last.userColor.name, last.timeControl?.id))
            },
            onChooseBot = { navController.navigateToTab(TopLevelTab.PLAY) },
            onOpenLesson = { id -> navController.navigate(Routes.lesson(id)) },
        )
    }
    state?.let { HomeScreen(it, completed, actions) }
}

private fun routeOf(action: StoryAction): String = when (action) {
    is StoryAction.FindMove -> Routes.tutor(action.gameId)
    is StoryAction.StudyGame -> Routes.tutor(action.gameId)
    is StoryAction.OpenReview -> Routes.review(action.gameId)
    StoryAction.Import -> Routes.IMPORT
}

/** Resolves navigation arguments into a bot game; unknown arguments fall back to going back. */
@Composable
internal fun BotGameRoute(arguments: Bundle?, onBack: () -> Unit, links: PostGameLinks) {
    val bot = arguments?.getString(Routes.ARG_BOT_ID)?.let(BotCatalog::byId)
    val color = arguments?.getString(Routes.ARG_COLOR)?.let { name -> Color.entries.firstOrNull { it.name == name } }
    val timeArg = arguments?.getString(Routes.ARG_TIME)
    val timeControl = timeArg?.takeUnless { it == Routes.UNTIMED }?.let(TimeControl::parse)
    val timeIsValid = timeArg == Routes.UNTIMED || timeControl != null
    if (bot == null || color == null || !timeIsValid) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val container = LocalAppContainer.current
    val viewModel: BotGameViewModel =
        viewModel(
            factory = BotGameViewModel.factory(
                bot,
                color,
                timeControl,
                container.botPlayer,
                container.gameSaver,
                container.backgroundGate,
            ),
        )
    BotGameScreen(viewModel, onBack, links)
}

@Composable
internal fun ImportRoute(navController: NavHostController) {
    val container = LocalAppContainer.current
    val reader = DocumentTextReader(LocalContext.current.contentResolver)
    ImportScreen(
        viewModel = viewModel(
            factory = ImportViewModel.factory(container.gameStore, container.chessComClient, container.importSettings),
        ),
        readDocument = reader::read,
        onBack = navController::popBackStack,
        onOpenGames = {
            navController.navigate(Routes.GAMES) { popUpTo(Routes.IMPORT) { inclusive = true } }
        },
    )
}

/** Resolves the lesson id; an unknown id goes back. "Next lesson" replaces this screen. */
@Composable
internal fun LessonRoute(arguments: Bundle?, navController: NavHostController) {
    val lesson = arguments?.getString(Routes.ARG_LESSON_ID)?.let(LessonCatalog::byId)
    if (lesson == null) {
        LaunchedEffect(Unit) { navController.popBackStack() }
        return
    }
    val container = LocalAppContainer.current
    val viewModel: LessonViewModel = viewModel(
        factory = LessonViewModel.factory(lesson, container.engine, container.lessonProgress),
    )
    val next = LessonCatalog.all.getOrNull(LessonCatalog.all.indexOf(lesson) + 1)
    LessonScreen(
        viewModel = viewModel,
        actions = LessonActions(
            onBack = navController::popBackStack,
            onNextLesson = next?.let { nextLesson ->
                { navController.navigate(Routes.lesson(nextLesson.id)) { popUpTo(Routes.LESSON) { inclusive = true } } }
            },
        ),
    )
}

@Composable
internal fun ReviewRoute(arguments: Bundle?, onBack: () -> Unit, onOpenTutor: (String) -> Unit) {
    val gameId = arguments?.getString(Routes.ARG_GAME_ID)
    if (gameId == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val container = LocalAppContainer.current
    val viewModel: ReviewViewModel = viewModel(
        factory = ReviewViewModel.factory(gameId, container.gameStore, container.reviewQueue, container.savedReviews),
    )
    ReviewScreen(viewModel, onBack, onOpenTutor = { onOpenTutor(gameId) })
}

/** The post-game tutor for a saved game; a missing id goes back. */
@Composable
internal fun TutorRoute(arguments: Bundle?, navController: NavHostController) {
    val gameId = arguments?.getString(Routes.ARG_GAME_ID)
    if (gameId == null) {
        LaunchedEffect(Unit) { navController.popBackStack() }
        return
    }
    val container = LocalAppContainer.current
    val viewModel: TutorViewModel = viewModel(
        factory = TutorViewModel.factory(
            gameId,
            container.gameStore,
            container.savedReviews,
            container.tutorQueue,
            username = { container.importSettings.username },
            mode = TutorModeSetting(
                isInDepth = { container.tutorSettings.inDepth },
                setInDepth = { container.tutorSettings.inDepth = it },
            ),
        ),
    )
    TutorScreen(
        viewModel = viewModel,
        actions = TutorActions(
            onBack = navController::popBackStack,
            onOpenLesson = { id -> navController.navigate(Routes.lesson(id)) },
            lessonTitle = { id -> LessonCatalog.byId(id)?.title },
            onTrain = { index -> navController.navigate(Routes.training(gameId, index)) },
        ),
    )
}

/** In-depth training for one tutor moment, played in the lesson screen once it is built. */
@Composable
internal fun TrainingRoute(arguments: Bundle?, onBack: () -> Unit) {
    val gameId = arguments?.getString(Routes.ARG_GAME_ID)
    val momentIndex = arguments?.getInt(Routes.ARG_MOMENT, -1) ?: -1
    if (gameId == null || momentIndex < 0) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val container = LocalAppContainer.current
    val training: TrainingViewModel = viewModel(
        factory = TrainingViewModel.factory(
            gameId,
            momentIndex,
            container.gameStore,
            container.savedReviews,
            container.tutorQueue,
        ),
    )
    val state by training.state.collectAsStateWithLifecycle()
    val ready = state as? TrainingUiState.Ready
    if (ready == null) {
        TrainingStatusScreen(state, onBack)
        return
    }
    // Training lessons are built per moment, so they are not recorded as finished catalogue lessons.
    val lesson: LessonViewModel = viewModel(
        key = ready.lesson.id,
        factory = LessonViewModel.factory(ready.lesson, container.engine, LessonProgressStore.NONE),
    )
    LessonScreen(viewModel = lesson, actions = LessonActions(onBack = onBack, onNextLesson = null))
}
