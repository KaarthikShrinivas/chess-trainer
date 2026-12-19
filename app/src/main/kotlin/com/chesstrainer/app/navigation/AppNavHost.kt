package com.chesstrainer.app.navigation

import android.os.Bundle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.chesstrainer.app.di.LocalAppContainer
import com.chesstrainer.app.feature.board.BoardScreen
import com.chesstrainer.app.feature.board.BoardViewModel
import com.chesstrainer.app.feature.botgame.BotGameScreen
import com.chesstrainer.app.feature.botgame.BotGameViewModel
import com.chesstrainer.app.feature.bots.BotPickerScreen
import com.chesstrainer.app.feature.games.GamesScreen
import com.chesstrainer.app.feature.games.GamesViewModel
import com.chesstrainer.app.feature.home.HomeActions
import com.chesstrainer.app.feature.home.HomeScreen
import com.chesstrainer.app.feature.importer.DocumentTextReader
import com.chesstrainer.app.feature.importer.ImportScreen
import com.chesstrainer.app.feature.importer.ImportViewModel
import com.chesstrainer.app.feature.learn.LearnScreen
import com.chesstrainer.app.feature.lesson.LessonActions
import com.chesstrainer.app.feature.lesson.LessonScreen
import com.chesstrainer.app.feature.lesson.LessonViewModel
import com.chesstrainer.app.feature.more.AboutScreen
import com.chesstrainer.app.feature.more.MoreScreen
import com.chesstrainer.app.feature.more.MoreSettings
import com.chesstrainer.app.feature.play.PlayScreen
import com.chesstrainer.app.feature.profile.LocalProfile
import com.chesstrainer.app.feature.profile.ProfileScreen
import com.chesstrainer.app.feature.profile.UserProfile
import com.chesstrainer.app.feature.review.ReviewScreen
import com.chesstrainer.app.feature.review.ReviewViewModel
import com.chesstrainer.app.feature.style.PlayStyleScreen
import com.chesstrainer.app.feature.style.PlayStyleViewModel
import com.chesstrainer.bots.BotCatalog
import com.chesstrainer.core.clock.TimeControl
import com.chesstrainer.core.model.Color
import com.chesstrainer.lessons.LessonCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** App shell: bottom menu on top-level tabs, full screen for the board and detail screens. */
@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val profileSource = LocalAppContainer.current.profileSource
    // Reloaded on every screen change, so imports and finished games show up at once.
    val profile by produceState(UserProfile.Guest, currentRoute) { value = withContext(Dispatchers.IO) { profileSource.load() } }

    CompositionLocalProvider(LocalProfile provides profile) {
        AppScaffold(navController, currentRoute)
    }
}

/** Bottom menu on top-level tabs; every screen's route. */
@Composable
private fun AppScaffold(navController: NavHostController, currentRoute: String?) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (TopLevelTab.isTopLevel(currentRoute)) {
                BottomMenu(currentRoute) { tab -> navController.navigateToTab(tab) }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                enterTransition = { ScreenTransitions.enter },
                exitTransition = { ScreenTransitions.exit },
                popEnterTransition = { ScreenTransitions.popEnter },
                popExitTransition = { ScreenTransitions.popExit },
            ) {
                composable(Routes.HOME) { HomeRoute(navController) }
                composable(Routes.GAMES) {
                    val container = LocalAppContainer.current
                    GamesScreen(
                        viewModel = viewModel(factory = GamesViewModel.factory(container.gameStore)),
                        onBack = navController::popBackStack,
                        onOpenGame = { id -> navController.navigate(Routes.review(id)) },
                        onOpenImport = { navController.navigate(Routes.IMPORT) },
                    )
                }
                composable(Routes.IMPORT) { ImportRoute(navController) }
                composable(
                    route = Routes.REVIEW,
                    arguments = listOf(navArgument(Routes.ARG_GAME_ID) { type = NavType.StringType }),
                ) { entry -> ReviewRoute(entry.arguments, onBack = navController::popBackStack) }
                composable(Routes.PLAY) {
                    PlayScreen(
                        onOpenBots = { navController.navigate(Routes.BOTS) },
                        onOpenBoard = { navController.navigate(Routes.BOARD) },
                    )
                }
                composable(Routes.BOTS) {
                    BotPickerScreen(
                        onBack = navController::popBackStack,
                        onPlay = { botId, color, time -> navController.navigate(Routes.botGame(botId, color.name, time?.id)) },
                    )
                }
                composable(
                    route = Routes.BOT_GAME,
                    arguments = listOf(
                        navArgument(Routes.ARG_BOT_ID) { type = NavType.StringType },
                        navArgument(Routes.ARG_COLOR) { type = NavType.StringType },
                        navArgument(Routes.ARG_TIME) { type = NavType.StringType },
                    ),
                ) { entry ->
                    BotGameRoute(
                        arguments = entry.arguments,
                        onBack = navController::popBackStack,
                        onOpenReview = { id -> navController.navigate(Routes.review(id)) },
                    )
                }
                composable(Routes.LEARN) {
                    val completed by LocalAppContainer.current.lessonProgress.completed.collectAsStateWithLifecycle()
                    LearnScreen(completed, onOpenLesson = { id -> navController.navigate(Routes.lesson(id)) })
                }
                composable(
                    route = Routes.LESSON,
                    arguments = listOf(navArgument(Routes.ARG_LESSON_ID) { type = NavType.StringType }),
                ) { entry -> LessonRoute(entry.arguments, navController) }
                composable(Routes.MORE) { MoreRoute(navController) }
                composable(Routes.PROFILE) {
                    ProfileScreen(
                        onBack = navController::popBackStack,
                        onOpenStyle = { navController.navigate(Routes.STYLE) },
                        onOpenGames = { navController.navigate(Routes.GAMES) },
                        onOpenImport = { navController.navigate(Routes.IMPORT) },
                    )
                }
                composable(Routes.STYLE) {
                    val container = LocalAppContainer.current
                    PlayStyleScreen(
                        viewModel = viewModel(
                            factory = PlayStyleViewModel.factory(container.gameStore, container.savedReviews, container.quickAnalyzer) {
                                container.openingBook
                            },
                        ),
                        onBack = navController::popBackStack,
                        onOpenImport = { navController.navigate(Routes.IMPORT) },
                    )
                }
                composable(Routes.BOARD) {
                    val container = LocalAppContainer.current
                    BoardScreen(
                        viewModel = viewModel(factory = BoardViewModel.factory(container.gameSaver, container.removeSavedGame)),
                        onBack = navController::popBackStack,
                        onOpenReview = { id -> navController.navigate(Routes.review(id)) },
                    )
                }
                composable(Routes.ABOUT) { AboutScreen(onBack = navController::popBackStack) }
            }
        }
    }
}

@Composable
private fun MoreRoute(navController: NavHostController) {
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
private fun HomeRoute(navController: NavHostController) {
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
private fun BotGameRoute(arguments: Bundle?, onBack: () -> Unit, onOpenReview: (String) -> Unit) {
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
        viewModel(factory = BotGameViewModel.factory(bot, color, timeControl, container.botPlayer, container.gameSaver))
    BotGameScreen(viewModel, onBack, onOpenReview)
}

@Composable
private fun ImportRoute(navController: NavHostController) {
    val container = LocalAppContainer.current
    val reader = DocumentTextReader(LocalContext.current.contentResolver)
    ImportScreen(
        viewModel = viewModel(factory = ImportViewModel.factory(container.gameStore, container.chessComClient, container.importSettings)),
        readDocument = reader::read,
        onBack = navController::popBackStack,
        onOpenGames = {
            navController.navigate(Routes.GAMES) { popUpTo(Routes.IMPORT) { inclusive = true } }
        },
    )
}

/** Resolves the lesson id; an unknown id goes back. "Next lesson" replaces this screen. */
@Composable
private fun LessonRoute(arguments: Bundle?, navController: NavHostController) {
    val lesson = arguments?.getString(Routes.ARG_LESSON_ID)?.let(LessonCatalog::byId)
    if (lesson == null) {
        LaunchedEffect(Unit) { navController.popBackStack() }
        return
    }
    val container = LocalAppContainer.current
    val viewModel: LessonViewModel = viewModel(factory = LessonViewModel.factory(lesson, container.engine, container.lessonProgress))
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
private fun ReviewRoute(arguments: Bundle?, onBack: () -> Unit) {
    val gameId = arguments?.getString(Routes.ARG_GAME_ID)
    if (gameId == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val container = LocalAppContainer.current
    val viewModel: ReviewViewModel = viewModel(
        factory = ReviewViewModel.factory(gameId, container.gameStore, container.gameAnalyzer) { container.openingBook },
    )
    ReviewScreen(viewModel, onBack)
}

@Composable
private fun BottomMenu(currentRoute: String?, onSelect: (TopLevelTab) -> Unit) {
    NavigationBar {
        TopLevelTab.entries.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(tab) },
                icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                label = { Text(tab.label) },
            )
        }
    }
}

/** Switches tabs without stacking copies, keeping each tab's state. */
private fun NavHostController.navigateToTab(tab: TopLevelTab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
