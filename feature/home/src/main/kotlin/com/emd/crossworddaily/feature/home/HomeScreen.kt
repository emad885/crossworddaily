package com.emd.crossworddaily.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emd.crossworddaily.core.data.model.CategorySummary
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.ui.R
import com.emd.crossworddaily.core.ui.component.AnimatedNumber
import com.emd.crossworddaily.core.ui.component.AppCard
import com.emd.crossworddaily.core.ui.component.CenteredContent
import com.emd.crossworddaily.core.ui.component.DailyPuzzleCard
import com.emd.crossworddaily.core.ui.component.IconTile
import com.emd.crossworddaily.core.ui.component.PackCard
import com.emd.crossworddaily.core.ui.component.PackTile
import com.emd.crossworddaily.core.ui.component.ProgressBar
import com.emd.crossworddaily.core.ui.component.ScreenHeader
import com.emd.crossworddaily.core.ui.component.ScreenPadding
import com.emd.crossworddaily.core.ui.component.SectionHeader
import com.emd.crossworddaily.core.ui.component.entrance
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme
import java.time.Duration
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun TodayRoute(
    onPuzzleClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    bannerAd: @Composable () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TodayScreen(
        state,
        onPuzzleClick,
        onCategoryClick,
        bannerAd,
        onNewPractice = { difficulty -> viewModel.newPractice(difficulty, onPuzzleClick) },
    )
}

private val DAY_FORMAT = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())

/** Streak lengths worth celebrating; the card shows progress to the next one. */
private val MILESTONES = listOf(3, 7, 14, 30, 50, 100, 365)

private fun descriptionFor(difficulty: Difficulty) = when (difficulty) {
    Difficulty.EASY -> "5×5 mini · 2 min"
    Difficulty.MEDIUM -> "9×9 · 10 min"
    Difficulty.HARD -> "13×13 · a challenge"
}

/**
 * Home: greeting, streak, today's three puzzles, the themed packs and endless practice. Phones get one
 * column; tablets and wide windows get today's puzzles beside the packs.
 */
@Composable
fun TodayScreen(
    state: HomeUiState,
    onPuzzleClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    bannerAd: @Composable () -> Unit = {},
    onNewPractice: (Difficulty) -> Unit = {},
) {
    val practice = @Composable { modifier: Modifier ->
        PracticeSection(
            practice = state.practice,
            building = state.buildingPractice,
            failed = state.practiceFailed,
            onNew = onNewPractice,
            onResume = onPuzzleClick,
            modifier = modifier,
        )
    }
    Column(Modifier.fillMaxSize()) {
        if (state.loading) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurface)
            }
        } else {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                if (maxWidth >= 840.dp) {
                    Row(
                        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 32.dp),
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                    ) {
                        Column(
                            Modifier.weight(1.1f).verticalScroll(rememberScrollState()).padding(vertical = 24.dp).testTag("today"),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) { DailySection(state, onPuzzleClick) }
                        Column(
                            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            PackGrid(state.categories, onCategoryClick)
                            practice(Modifier.padding(top = 12.dp))
                        }
                    }
                } else {
                    CenteredContent {
                        Column(
                            Modifier
                                .verticalScroll(rememberScrollState())
                                .statusBarsPadding()
                                .padding(vertical = 20.dp)
                                .testTag("today"),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Column(Modifier.padding(horizontal = ScreenPadding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                DailySection(state, onPuzzleClick)
                            }
                            PackCarousel(state.categories, onCategoryClick)
                            practice(Modifier.padding(horizontal = ScreenPadding).entrance(8))
                        }
                    }
                }
            }
        }
        bannerAd()
    }
}

@Composable
private fun ColumnScope.DailySection(state: HomeUiState, onPuzzleClick: (String) -> Unit) {
    val greeting = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    ScreenHeader(title = greeting, eyebrow = state.today.format(DAY_FORMAT), modifier = Modifier.entrance(0))
    StreakCard(state.streak, Modifier.entrance(1))
    SectionHeader("Today's puzzles", Modifier.entrance(2), trailing = solvedSummary(state))
    state.olderDate?.let { date ->
        Text(
            "Today's puzzles aren't ready yet. Here are the latest, from ${date.format(DAY_FORMAT)}.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (state.puzzles.isEmpty()) {
        Text("No daily puzzles yet. Check back soon!", style = MaterialTheme.typography.bodyLarge)
    }
    state.puzzles.forEachIndexed { index, puzzle ->
        DailyPuzzleCard(
            puzzle = puzzle,
            description = descriptionFor(puzzle.difficulty),
            onClick = { onPuzzleClick(puzzle.id) },
            modifier = Modifier.entrance(3 + index),
        )
    }
    if (state.olderDate == null && state.puzzles.size > 1 && state.puzzles.all { it.status == PuzzleStatus.SOLVED }) {
        AllDoneCard(Modifier.entrance(6))
    }
}

/** Shown once every one of today's puzzles is solved: well done, and when the next ones arrive. */
@Composable
private fun AllDoneCard(modifier: Modifier = Modifier) {
    val colors = CrosswordTheme.colors
    val untilMidnight = remember { Duration.between(LocalTime.now(), LocalTime.MAX).toMinutes() + 1 }
    val wait = if (untilMidnight >= 60) "${untilMidnight / 60}h ${untilMidnight % 60}m" else "${untilMidnight}m"
    AppCard(modifier.fillMaxWidth().testTag("all-done"), color = colors.accentSoft, border = false, elevation = 0.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconTile(color = colors.accent, size = 44.dp, shape = CircleShape) {
                Icon(painterResource(R.drawable.ic_trophy), contentDescription = null, tint = colors.hero, modifier = Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("All done for today!", style = MaterialTheme.typography.titleMedium)
                Text(
                    "New puzzles in $wait. Fancy more? Try a themed pack or endless practice below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun solvedSummary(state: HomeUiState): String? {
    if (state.puzzles.isEmpty()) return null
    val solved = state.puzzles.count { it.status == PuzzleStatus.SOLVED }
    return "$solved of ${state.puzzles.size} solved"
}

/** The ink "hero" card: current streak with a gold flame and the next milestone. */
@Composable
private fun StreakCard(streak: Int, modifier: Modifier = Modifier) {
    val colors = CrosswordTheme.colors
    val next = MILESTONES.firstOrNull { it > streak } ?: (streak + 1)
    val previous = MILESTONES.lastOrNull { it <= streak } ?: 0
    AppCard(modifier = modifier.fillMaxWidth(), color = colors.hero, border = false, elevation = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            IconTile(color = colors.accent.copy(alpha = 0.18f), size = 56.dp, shape = CircleShape) {
                Icon(painterResource(R.drawable.ic_flame), contentDescription = null, tint = colors.accent, modifier = Modifier.size(30.dp))
            }
            Column(Modifier.weight(1f)) {
                if (streak > 0) {
                    // Merged so screen readers say "2, day streak" as one item.
                    Row(Modifier.semantics(mergeDescendants = true) {}.testTag("streak"), verticalAlignment = Alignment.Bottom) {
                        AnimatedNumber(streak, style = MaterialTheme.typography.displaySmall, color = colors.onHero)
                        Text(
                            " day streak",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onHero,
                            modifier = Modifier.padding(bottom = 6.dp, start = 4.dp),
                        )
                    }
                    Text(
                        "${next - streak} more to reach $next days",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onHeroMuted,
                    )
                } else {
                    Text("Start a streak", style = MaterialTheme.typography.headlineSmall, color = colors.onHero, modifier = Modifier.testTag("streak"))
                    Text("Solve any of today's puzzles to begin.", style = MaterialTheme.typography.bodySmall, color = colors.onHeroMuted)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        ProgressBar(
            progress = (streak - previous).toFloat() / (next - previous),
            color = colors.accent,
            track = colors.onHero.copy(alpha = 0.12f),
        )
    }
}

@Composable
private fun PackCarousel(categories: List<CategorySummary>, onCategoryClick: (String) -> Unit) {
    if (categories.isEmpty()) return
    SectionHeader(
        "Themed packs",
        Modifier.padding(horizontal = ScreenPadding).entrance(6),
        trailing = "${categories.sumOf { it.solved }}/${categories.sumOf { it.total }}",
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.entrance(7),
    ) {
        items(categories, key = { it.category.id }) { category ->
            PackTile(category, onClick = { onCategoryClick(category.category.id) })
        }
    }
}

/** Wide layout: packs as a list beside today's puzzles (aligned with the section below the greeting). */
@Composable
private fun ColumnScope.PackGrid(categories: List<CategorySummary>, onCategoryClick: (String) -> Unit) {
    if (categories.isEmpty()) return
    SectionHeader("Themed packs", Modifier.padding(top = 72.dp))
    categories.forEachIndexed { index, category ->
        PackCard(category, onClick = { onCategoryClick(category.category.id) }, modifier = Modifier.entrance(4 + index))
    }
}
