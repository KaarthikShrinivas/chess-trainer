package com.chesstrainer.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.chesstrainer.app.feature.board.BoardScreen
import com.chesstrainer.app.feature.home.HomeScreen
import com.chesstrainer.app.feature.learn.LearnScreen
import com.chesstrainer.app.feature.more.AboutScreen
import com.chesstrainer.app.feature.more.MoreScreen
import com.chesstrainer.app.feature.play.PlayScreen
import com.chesstrainer.app.feature.profile.ProfileScreen
import com.chesstrainer.app.ui.theme.AppColors

/** App shell: bottom menu on top-level tabs, full screen for the board and detail screens. */
@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = AppColors.Background,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (TopLevelTab.isTopLevel(currentRoute)) {
                BottomMenu(currentRoute) { tab -> navController.navigateToTab(tab) }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            NavHost(navController = navController, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                    HomeScreen(
                        onOpenProfile = { navController.navigate(Routes.PROFILE) },
                        onOpenBoard = { navController.navigate(Routes.BOARD) },
                    )
                }
                composable(Routes.PLAY) { PlayScreen(onOpenBoard = { navController.navigate(Routes.BOARD) }) }
                composable(Routes.LEARN) { LearnScreen() }
                composable(Routes.MORE) {
                    MoreScreen(
                        onOpenProfile = { navController.navigate(Routes.PROFILE) },
                        onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    )
                }
                composable(Routes.PROFILE) { ProfileScreen(onBack = navController::popBackStack) }
                composable(Routes.BOARD) { BoardScreen(onBack = navController::popBackStack) }
                composable(Routes.ABOUT) { AboutScreen(onBack = navController::popBackStack) }
            }
        }
    }
}

@Composable
private fun BottomMenu(currentRoute: String?, onSelect: (TopLevelTab) -> Unit) {
    NavigationBar(containerColor = AppColors.Surface) {
        TopLevelTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(tab.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = AppColors.Accent,
                    selectedTextColor = AppColors.Accent,
                    unselectedIconColor = AppColors.TextSecondary,
                    unselectedTextColor = AppColors.TextSecondary,
                    indicatorColor = AppColors.SurfaceRaised,
                ),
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
