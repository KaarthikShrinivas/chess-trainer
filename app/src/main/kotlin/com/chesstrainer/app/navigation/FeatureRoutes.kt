package com.chesstrainer.app.navigation

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.chesstrainer.app.di.LocalAppContainer
import com.chesstrainer.app.feature.botgame.BotGameScreen
import com.chesstrainer.app.feature.botgame.BotGameViewModel
import com.chesstrainer.app.feature.game.PostGameLinks
import com.chesstrainer.app.feature.games.GamesViewModel
import com.chesstrainer.app.feature.home.HomeActions
import com.chesstrainer.app.feature.home.HomeScreen
import com.chesstrainer.app.feature.importer.DocumentTextReader
import com.chesstrainer.app.feature.importer.ImportScreen
import com.chesstrainer.app.feature.importer.ImportViewModel
import com.chesstrainer.app.feature.learn.LessonProgressStore
import com.chesstrainer.app.feature.lesson.LessonActions
import com.chesstrainer.app.feature.lesson.LessonScreen
import com.chesstrainer.app.feature.lesson.LessonViewModel
import com.chesstrainer.app.feature.more.MoreScreen
import com.chesstrainer.app.feature.more.MoreSettings
import com.chesstrainer.app.feature.review.ReviewScreen
import com.chesstrainer.app.feature.review.ReviewViewModel
import com.chesstrainer.app.feature.training.TrainingStatusScreen
import com.chesstrainer.app.feature.training.TrainingUiState
import com.chesstrainer.app.feature.training.TrainingViewModel
import com.chesstrainer.app.feature.tutor.TutorActions
import com.chesstrainer.app.feature.tutor.TutorModeSetting
import com.chesstrainer.app.feature.tutor.TutorScreen
import com.chesstrainer.app.feature.tutor.TutorViewModel
import com.chesstrainer.bots.BotCatalog
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.model.Color
import com.chesstrainer.lessons.LessonCatalog

// Screen entry points: each resolves its arguments and dependencies, then shows its screen.

@Composable
internal fun MoreRoute(navController: NavHostController) {
    val container = LocalAppContainer.current
    val sound = container.soundSettings
    val appearance = container.appearanceSettings
    val soundsEnabled by sound.enabled.collectAsStateWithLifecycle()
    val haptics by appearance.haptics.collectAsStateWithLifecycle()
    val themeMode by appearance.themeMode.collectAsStateWithLifecycle()
    val boardTheme by appearance.boardTheme.collectAsStateWithLifecycle()
    MoreScreen(
        settings = MoreSettings(
            soundsEnabled = soundsEnabled,
            onSoundsChanged = sound::setEnabled,
            hapticsEnabled = haptics,
            onHapticsChanged = appearance::setHaptics,
            themeMode = themeMode,
            onThemeMode = appearance::setThemeMode,
            boardTheme = boardTheme,
            onBoardTheme = appearance::setBoardTheme,
        ),
        onOpenProfile = { navController.navigate(Routes.PROFILE) },
        onOpenImport = { navController.navigate(Routes.IMPORT) },
        onOpenAbout = { navController.navigate(Routes.ABOUT) },
    )
}

@Composable
internal fun HomeRoute(navController: NavHostController) {
    val container = LocalAppContainer.current
    val gamesViewModel: GamesViewModel = viewModel(factory = GamesViewModel.factory(container.gameStore))
    val games by gamesViewModel.games.collectAsStateWithLifecycle()
    // Refreshed each time Home shows, so a finished or imported game appears at once.
    LaunchedEffect(Unit) { gamesViewModel.refresh() }
    val actions = remember(navController) {
        HomeActions(
            openProfile = { navController.navigate(Routes.PROFILE) },
            openBots = { navController.navigate(Routes.BOTS) },
            openBoard = { navController.navigate(Routes.BOARD) },
            openGames = { navController.navigate(Routes.GAMES) },
            openImport = { navController.navigate(Routes.IMPORT) },
            openStyle = { navController.navigate(Routes.STYLE) },
            openGame = { id -> navController.navigate(Routes.review(id)) },
        )
    }
    HomeScreen(games = games.orEmpty(), actions = actions)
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
