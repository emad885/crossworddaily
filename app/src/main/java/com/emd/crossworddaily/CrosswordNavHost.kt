package com.emd.crossworddaily

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.emd.crossworddaily.core.ui.R
import com.emd.crossworddaily.feature.archive.ArchiveRoute
import com.emd.crossworddaily.feature.archive.archiveScreens
import com.emd.crossworddaily.feature.archive.navigateToCategory
import com.emd.crossworddaily.feature.home.OnboardingRoute
import com.emd.crossworddaily.feature.home.TodayRoute
import com.emd.crossworddaily.feature.home.onboardingScreen
import com.emd.crossworddaily.feature.home.todayScreen
import com.emd.crossworddaily.feature.puzzle.PuzzleHooks
import com.emd.crossworddaily.feature.puzzle.navigateToPuzzle
import com.emd.crossworddaily.feature.puzzle.puzzleScreen
import com.emd.crossworddaily.feature.settings.SettingsExternalActions
import com.emd.crossworddaily.feature.settings.SettingsRoute
import com.emd.crossworddaily.feature.settings.settingsScreen
import com.emd.crossworddaily.feature.stats.StatsRoute
import com.emd.crossworddaily.feature.stats.statsScreen
import kotlin.reflect.KClass

/** The four tabs in the bottom bar. */
private enum class Tab(val route: Any, val routeClass: KClass<*>, val label: String, val icon: Int) {
    TODAY(TodayRoute, TodayRoute::class, "Today", R.drawable.ic_today),
    ARCHIVE(ArchiveRoute, ArchiveRoute::class, "Archive", R.drawable.ic_history),
    STATS(StatsRoute, StatsRoute::class, "Stats", R.drawable.ic_bar_chart),
    SETTINGS(SettingsRoute, SettingsRoute::class, "Settings", R.drawable.ic_settings),
}

/**
 * Everything the app shell provides to screens from modules they don't depend on:
 * ads, billing, consent and links. Wired up in MainActivity.
 */
data class AppServices(
    val bannerAd: @Composable () -> Unit = {},
    val settingsActions: @Composable () -> SettingsExternalActions = { SettingsExternalActions() },
    val puzzleHooks: @Composable () -> PuzzleHooks = { PuzzleHooks() },
    /** Called when the player finishes onboarding (e.g. to ask for notification permission). */
    val onOnboardingFinished: () -> Unit = {},
)

/**
 * The app's screens and how they connect. Each feature module contributes its own
 * destinations, so the app only wires them together. The bottom bar shows on the tabs
 * and hides while playing a puzzle.
 */
@Composable
fun CrosswordNavHost(
    showOnboarding: Boolean,
    services: AppServices = AppServices(),
    navController: NavHostController = rememberNavController(),
) {
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val currentTab = if (destination == null) {
        Tab.TODAY.takeUnless { showOnboarding } // first frame, before the NavHost has a destination
    } else {
        Tab.entries.firstOrNull { tab -> destination.hierarchy.any { it.hasRoute(tab.routeClass) } }
    }

    Scaffold(
        bottomBar = {
            if (currentTab != null) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == currentTab,
                            onClick = { navController.navigateToTab(tab) },
                            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("tab-${tab.label}"),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = if (showOnboarding) OnboardingRoute else TodayRoute,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            onboardingScreen(
                onFinished = {
                    services.onOnboardingFinished()
                    navController.navigate(TodayRoute) { popUpTo<OnboardingRoute> { inclusive = true } }
                },
            )
            todayScreen(
                onPuzzleClick = navController::navigateToPuzzle,
                onCategoryClick = navController::navigateToCategory,
                bannerAd = services.bannerAd,
            )
            archiveScreens(
                onPuzzleClick = navController::navigateToPuzzle,
                onCategoryClick = navController::navigateToCategory,
                onBack = navController::popBackStack,
                bannerAd = services.bannerAd,
            )
            statsScreen(bannerAd = services.bannerAd)
            settingsScreen(
                external = {
                    val actions = services.settingsActions()
                    actions.copy(
                        onReplayOnboarding = { navController.navigate(OnboardingRoute) },
                    )
                },
            )
            puzzleScreen(onBack = navController::popBackStack, hooks = services.puzzleHooks)
        }
    }
}

/** Standard tab switching: one copy of each tab, state kept when switching back. */
private fun NavHostController.navigateToTab(tab: Tab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

