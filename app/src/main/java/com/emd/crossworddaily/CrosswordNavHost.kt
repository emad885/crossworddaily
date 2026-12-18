package com.emd.crossworddaily

import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideIn
import androidx.compose.animation.slideOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.emd.crossworddaily.core.ui.component.EaseOutSoft
import com.emd.crossworddaily.core.ui.component.pressScale
import com.emd.crossworddaily.core.ui.component.softShadow
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme
import com.emd.crossworddaily.core.ui.theme.DisplayFont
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
import com.emd.crossworddaily.feature.puzzle.replacePuzzle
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
 * destinations, so the app only wires them together.
 *
 * Phones get a floating tab bar at the bottom; tablets and landscape get a side rail.
 * Both hide while playing a puzzle. Screens cross-fade with a slight zoom.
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

    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val useRail = maxWidth >= 600.dp && maxWidth > maxHeight
        val tabs: @Composable (Modifier) -> Unit = { modifier ->
            AnimatedVisibility(
                visible = currentTab != null,
                enter = fadeIn(tween(250)) + slideIn(tween(350, easing = EaseOutSoft)) {
                    if (useRail) IntOffset(-it.width, 0) else IntOffset(0, it.height)
                },
                exit = fadeOut(tween(150)) + slideOut(tween(250)) {
                    if (useRail) IntOffset(-it.width, 0) else IntOffset(0, it.height)
                },
                modifier = modifier,
            ) {
                val selected = currentTab ?: Tab.TODAY
                if (useRail) {
                    TabRail(selected, onSelect = { navController.navigateToTab(it) })
                } else {
                    FloatingTabBar(selected, onSelect = { navController.navigateToTab(it) })
                }
            }
        }

        if (useRail) {
            Row(Modifier.fillMaxSize()) {
                tabs(Modifier)
                AppNavHost(showOnboarding, services, navController, Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                AppNavHost(showOnboarding, services, navController, Modifier.weight(1f))
                tabs(Modifier)
            }
        }
        // On the tab screens, content scrolls under a cream strip behind the status bar,
        // so it never collides with the clock. (Puzzle and pack screens draw their own.)
        if (currentTab != null) {
            val background = MaterialTheme.colorScheme.background
            Column(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(background.copy(alpha = 0.97f)),
                )
                // A short fade below the strip, so content dissolves rather than being cut off.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .background(Brush.verticalGradient(listOf(background.copy(alpha = 0.97f), background.copy(alpha = 0f)))),
                )
            }
        }
    }
}

@Composable
private fun AppNavHost(
    showOnboarding: Boolean,
    services: AppServices,
    navController: NavHostController,
    modifier: Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = if (showOnboarding) OnboardingRoute else TodayRoute,
        modifier = modifier,
        enterTransition = { fadeIn(tween(320, delayMillis = 60)) + scaleIn(tween(380, easing = EaseOutSoft), initialScale = 0.97f) },
        exitTransition = { fadeOut(tween(160)) },
        popEnterTransition = { fadeIn(tween(320, delayMillis = 60)) + scaleIn(tween(380, easing = EaseOutSoft), initialScale = 1.03f) },
        popExitTransition = { fadeOut(tween(160)) + scaleOut(tween(200), targetScale = 0.97f) },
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
        puzzleScreen(
            onBack = navController::popBackStack,
            onOpenPuzzle = navController::replacePuzzle,
            hooks = services.puzzleHooks,
        )
    }
}

/**
 * Phone navigation: a floating rounded bar. The selected tab grows into an ink pill
 * showing its label; the others are just icons.
 */
@Composable
private fun FloatingTabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val shape = RoundedCornerShape(32.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .softShadow(shape, 18.dp)
            .clip(shape)
            .background(CrosswordTheme.colors.card)
            .border(1.dp, CrosswordTheme.colors.hairline, shape)
            .selectableGroup()
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { tab -> TabItem(tab, tab == selected, vertical = false) { onSelect(tab) } }
    }
}

/**
 * Tablet / landscape navigation: a slim rail on the left with the brand mark on top.
 * On short screens (phones in landscape) the mark is dropped and the rail can scroll.
 */
@Composable
private fun TabRail(selected: Tab, onSelect: (Tab) -> Unit) {
    BoxWithConstraints(
        Modifier
            .fillMaxHeight()
            .width(96.dp)
            .background(CrosswordTheme.colors.card)
            .border(1.dp, CrosswordTheme.colors.hairline)
            .systemBarsPadding(),
    ) {
        val compact = maxHeight < 480.dp
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .selectableGroup()
                .padding(vertical = if (compact) 8.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 12.dp),
        ) {
            if (!compact) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("CD", style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFont), color = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.height(16.dp))
            }
            Tab.entries.forEach { tab -> TabItem(tab, tab == selected, vertical = true, compact = compact) { onSelect(tab) } }
        }
    }
}

@Composable
private fun TabItem(tab: Tab, selected: Boolean, vertical: Boolean, compact: Boolean = false, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val background by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0f),
        tween(250),
        label = "tabBackground",
    )
    val content by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        tween(250),
        label = "tabContent",
    )
    val itemModifier = Modifier
        .pressScale(interaction, 0.92f)
        .clip(if (vertical) RoundedCornerShape(20.dp) else CircleShape)
        .background(background)
        .selectable(selected = selected, interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick)
        .testTag("tab-${tab.label}")
    if (vertical) {
        Column(
            itemModifier.width(72.dp).padding(vertical = if (compact) 8.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(painterResource(tab.icon), contentDescription = null, tint = content, modifier = Modifier.size(24.dp))
            Text(tab.label, style = MaterialTheme.typography.labelMedium, color = content)
        }
    } else {
        Row(
            itemModifier.animateContentSize(spring(dampingRatio = 0.8f, stiffness = 500f)).height(48.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(painterResource(tab.icon), contentDescription = if (selected) null else tab.label, tint = content, modifier = Modifier.size(22.dp))
            if (selected) Text(tab.label, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
        }
    }
}

/** Standard tab switching: one copy of each tab, state kept when switching back. */
private fun NavHostController.navigateToTab(tab: Tab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

