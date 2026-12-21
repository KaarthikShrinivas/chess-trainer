package com.chesstrainer.app.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.chesstrainer.app.di.LocalAppContainer
import com.chesstrainer.app.feature.board.BoardScreen
import com.chesstrainer.app.feature.board.BoardViewModel
import com.chesstrainer.app.feature.bots.BotPickerScreen
import com.chesstrainer.app.feature.game.PostGameLinks
import com.chesstrainer.app.feature.games.GameJobs
import com.chesstrainer.app.feature.games.GamesScreen
import com.chesstrainer.app.feature.games.GamesViewModel
import com.chesstrainer.app.feature.learn.LearnScreen
import com.chesstrainer.app.feature.more.AboutScreen
import com.chesstrainer.app.feature.play.PlayScreen
import com.chesstrainer.app.feature.profile.ProfileScreen
import com.chesstrainer.app.feature.style.PlayStyleScreen
import com.chesstrainer.app.feature.style.PlayStyleViewModel

/** Every screen's route, grouped by the part of the app it belongs to. */
internal fun NavGraphBuilder.appGraph(navController: NavHostController) {
    homeRoutes(navController)
    playRoutes(navController)
    learnRoutes(navController)
    trainingRoutes(navController)
    moreRoutes(navController)
}

/** In-depth training opened from the tutor. */
private fun NavGraphBuilder.trainingRoutes(navController: NavHostController) {
    composable(
        Routes.TRAINING,
        arguments = listOf(
            navArgument(Routes.ARG_GAME_ID) { type = NavType.StringType },
            navArgument(Routes.ARG_MOMENT) { type = NavType.IntType },
        ),
    ) { entry -> TrainingRoute(entry.arguments, onBack = navController::popBackStack) }
}

/** Home, saved games, import, review, profile and play style. */
private fun NavGraphBuilder.homeRoutes(navController: NavHostController) {
    composable(Routes.HOME) { HomeRoute(navController) }
    composable(Routes.GAMES) {
        val container = LocalAppContainer.current
        val reviewJobs by container.reviewQueue.jobs.collectAsStateWithLifecycle()
        val tutorJobs by container.tutorQueue.jobs.collectAsStateWithLifecycle()
        GamesScreen(
            viewModel = viewModel(factory = GamesViewModel.factory(container.gameStore)),
            onBack = navController::popBackStack,
            onOpenGame = { id -> navController.navigate(Routes.review(id)) },
            onOpenImport = { navController.navigate(Routes.IMPORT) },
            jobs = GameJobs(review = reviewJobs, tutor = tutorJobs),
        )
    }
    composable(Routes.IMPORT) { ImportRoute(navController) }
    composable(
        route = Routes.REVIEW,
        arguments = listOf(navArgument(Routes.ARG_GAME_ID) { type = NavType.StringType }),
    ) { entry ->
        ReviewRoute(
            entry.arguments,
            onBack = navController::popBackStack,
            onOpenTutor = { id -> navController.navigate(Routes.tutor(id)) },
        )
    }
    composable(
        route = Routes.TUTOR,
        arguments = listOf(navArgument(Routes.ARG_GAME_ID) { type = NavType.StringType }),
    ) { entry -> TutorRoute(entry.arguments, navController) }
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
                factory = PlayStyleViewModel.factory(
                    container.gameStore,
                    container.savedReviews,
                    container.quickAnalyzer,
                ) {
                    container.openingBook
                },
            ),
            onBack = navController::popBackStack,
            onOpenImport = { navController.navigate(Routes.IMPORT) },
        )
    }
}

/** Bots, bot games and the analysis board. */
private fun NavGraphBuilder.playRoutes(navController: NavHostController) {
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
            links = PostGameLinks(
                onOpenReview = { id -> navController.navigate(Routes.review(id)) },
                onOpenTutor = { id -> navController.navigate(Routes.tutor(id)) },
            ),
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
}

/** Lessons. */
private fun NavGraphBuilder.learnRoutes(navController: NavHostController) {
    composable(Routes.LEARN) {
        val completed by LocalAppContainer.current.lessonProgress.completed.collectAsStateWithLifecycle()
        LearnScreen(completed, onOpenLesson = { id -> navController.navigate(Routes.lesson(id)) })
    }
    composable(
        route = Routes.LESSON,
        arguments = listOf(navArgument(Routes.ARG_LESSON_ID) { type = NavType.StringType }),
    ) { entry -> LessonRoute(entry.arguments, navController) }
}

/** Settings and about. */
private fun NavGraphBuilder.moreRoutes(navController: NavHostController) {
    composable(Routes.MORE) { MoreRoute(navController) }
    composable(Routes.ABOUT) { AboutScreen(onBack = navController::popBackStack) }
}
