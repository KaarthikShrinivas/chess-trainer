package com.chesstrainer.app.navigation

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.chesstrainer.app.di.LocalAppContainer
import com.chesstrainer.app.feature.profile.LocalProfile
import com.chesstrainer.app.feature.profile.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** App shell: bottom menu on top-level tabs, full screen for the board and detail screens. */
@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val profileSource = LocalAppContainer.current.profileSource
    // Reloaded on every screen change, so imports and finished games show up at once.
    val profile by produceState(UserProfile.Guest, currentRoute) {
        value =
            withContext(Dispatchers.IO) { profileSource.load() }
    }

    CompositionLocalProvider(LocalProfile provides profile) {
        AppScaffold(navController, currentRoute)
    }
}

/** Bottom menu on top-level tabs around the navigation graph. */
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
                appGraph(navController)
            }
        }
    }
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
