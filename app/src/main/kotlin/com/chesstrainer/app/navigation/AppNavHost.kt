package com.chesstrainer.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.chesstrainer.app.ui.components.Hairline
import com.chesstrainer.core.game.label

private val MENU_HEIGHT = 64.dp
private val MENU_MARK = 8.dp

/** App shell: bottom menu on the tabs, full screen for the board and detail screens. */
@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    AppScaffold(navController, currentRoute)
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

/** The tabs as words; a small square marks the open one. */
@Composable
internal fun BottomMenu(currentRoute: String?, onSelect: (TopLevelTab) -> Unit) {
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
    Column(Modifier.background(MaterialTheme.colorScheme.background).windowInsetsPadding(insets)) {
        Hairline()
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            TopLevelTab.entries.forEach { tab ->
                MenuItem(tab.label, isSelected = tab.route == currentRoute, Modifier.weight(1f)) { onSelect(tab) }
            }
        }
    }
}

@Composable
private fun MenuItem(label: String, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.selectable(isSelected, role = Role.Tab, onClick = onClick).heightIn(min = MENU_HEIGHT),
        verticalArrangement = Arrangement.spacedBy(MENU_MARK, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(MENU_MARK).background(if (isSelected) colors.primary else Color.Transparent))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/** Switches tabs without stacking copies, keeping each tab's state. */
internal fun NavHostController.navigateToTab(tab: TopLevelTab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
