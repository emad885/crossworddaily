package com.emd.crossworddaily.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import com.emd.crossworddaily.core.ui.R
import com.emd.crossworddaily.core.ui.component.AnimatedNumber
import com.emd.crossworddaily.core.ui.component.AppCard
import com.emd.crossworddaily.core.ui.component.CenteredContent
import com.emd.crossworddaily.core.ui.component.Eyebrow
import com.emd.crossworddaily.core.ui.component.Pill
import com.emd.crossworddaily.core.ui.component.ProgressBar
import com.emd.crossworddaily.core.ui.component.ScreenHeader
import com.emd.crossworddaily.core.ui.component.ScreenPadding
import com.emd.crossworddaily.core.ui.component.SectionHeader
import com.emd.crossworddaily.core.ui.component.entrance
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.emd.crossworddaily.core.data.PuzzleRepository
import com.emd.crossworddaily.core.data.stats.Stats
import com.emd.crossworddaily.core.data.stats.StatsCalculator
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.ui.component.color
import com.emd.crossworddaily.core.ui.component.formatElapsed
import com.emd.crossworddaily.core.ui.component.label
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.Serializable

@Serializable
object StatsRoute

fun NavGraphBuilder.statsScreen(bannerAd: @Composable () -> Unit = {}) {
    composable<StatsRoute> { StatsRoute(bannerAd) }
}

data class StatsUiState(val today: LocalDate, val stats: Stats? = null)

@HiltViewModel
class StatsViewModel @Inject constructor(repository: PuzzleRepository, clock: Clock) : ViewModel() {
    private val today = LocalDate.now(clock)
    val uiState: StateFlow<StatsUiState> = repository.observeSolves()
        .map { StatsUiState(today, StatsCalculator.calculate(it, today, clock.zone)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState(today))
}

@Composable
internal fun StatsRoute(bannerAd: @Composable () -> Unit, viewModel: StatsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StatsScreen(state, bannerAd)
}

@Composable
fun StatsScreen(state: StatsUiState, bannerAd: @Composable () -> Unit = {}) {
    val stats = state.stats
    Column(Modifier.fillMaxSize()) {
        CenteredContent(Modifier.weight(1f)) {
            LazyColumn(
                Modifier.fillMaxSize().testTag("stats"),
                contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    ScreenHeader("Statistics", eyebrow = "Your progress", modifier = Modifier.statusBarsPadding().padding(top = 20.dp).entrance(0))
                }
                if (stats != null) {
                    item { StreakHero(stats.currentStreak, stats.bestStreak, Modifier.entrance(1)) }
                    item {
                        Row(Modifier.entrance(2), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatTile(Modifier.weight(1f), "Puzzles solved") {
                                AnimatedNumber(stats.totalSolved, style = MaterialTheme.typography.headlineLarge)
                            }
                            StatTile(Modifier.weight(1f), "Hints per puzzle") {
                                Text(if (stats.totalSolved == 0) "–" else "%.1f".format(stats.averageHints), style = MaterialTheme.typography.headlineLarge)
                            }
                        }
                    }
                    item { StreakCalendar(state.today, stats.streakDays, Modifier.entrance(3)) }
                    item { SectionHeader("By difficulty") }
                    val most = Difficulty.entries.maxOf { stats.byDifficulty.getValue(it).solved }.coerceAtLeast(1)
                    Difficulty.entries.forEach { difficulty ->
                        val d = stats.byDifficulty.getValue(difficulty)
                        item(key = difficulty.name) {
                            AppCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, elevation = 6.dp, contentPadding = PaddingValues(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(difficulty.color()))
                                    Text(difficulty.label(), Modifier.weight(1f).padding(start = 10.dp), style = MaterialTheme.typography.titleMedium)
                                    Text("${d.solved} solved", style = MaterialTheme.typography.labelLarge)
                                }
                                Spacer(Modifier.height(10.dp))
                                ProgressBar(d.solved.toFloat() / most, color = difficulty.color(), track = difficulty.color().copy(alpha = 0.12f))
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    if (d.solved == 0) "No solves yet" else "Avg ${formatElapsed(d.averageMillis!!)} · Best ${formatElapsed(d.bestMillis!!)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            "A day counts towards your streak when you solve one of that day's puzzles on the day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
        bannerAd()
    }
}

/** Current streak (big, with a flame) and best streak, on the ink hero card. */
@Composable
private fun StreakHero(current: Int, best: Int, modifier: Modifier = Modifier) {
    val colors = CrosswordTheme.colors
    AppCard(modifier.fillMaxWidth(), color = colors.hero, border = false, elevation = 16.dp, contentPadding = PaddingValues(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(painterResource(R.drawable.ic_flame), contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                    Eyebrow("Current streak", color = colors.onHeroMuted)
                }
                Row(Modifier.semantics(mergeDescendants = true) {}.testTag("current-streak"), verticalAlignment = Alignment.Bottom) {
                    AnimatedNumber(current, style = MaterialTheme.typography.displayLarge, color = colors.onHero)
                    Text(
                        if (current == 1) " day" else " days",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onHeroMuted,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }
            Box(Modifier.width(1.dp).height(72.dp).background(colors.onHero.copy(alpha = 0.12f)))
            Column(Modifier.padding(start = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(painterResource(R.drawable.ic_trophy), contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
                AnimatedNumber(best, style = MaterialTheme.typography.headlineMedium, color = colors.onHero, modifier = Modifier.testTag("best-streak"))
                Eyebrow("Best", color = colors.onHeroMuted)
            }
        }
    }
}

@Composable
private fun StatTile(modifier: Modifier, label: String, value: @Composable () -> Unit) {
    AppCard(modifier, shape = MaterialTheme.shapes.medium, elevation = 6.dp, contentPadding = PaddingValues(18.dp)) {
        value()
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** This month as a grid; days that count towards the streak are gold, today is ringed. */
@Composable
private fun StreakCalendar(today: LocalDate, streakDays: Set<LocalDate>, modifier: Modifier = Modifier) {
    val month = YearMonth.from(today)
    val leadingBlanks = month.atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value
    val cells = List(leadingBlanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    val colors = CrosswordTheme.colors
    AppCard(modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            Pill(streakDays.count { YearMonth.from(it) == month }.let { if (it == 1) "1 day" else "$it days" }, icon = R.drawable.ic_flame, color = colors.accentSoft, iconTint = colors.accent)
        }
        Spacer(Modifier.height(12.dp))
        Row {
            DayOfWeek.entries.forEach {
                Text(
                    it.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        cells.chunked(7).forEach { week ->
            Row {
                week.forEach { day ->
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                        if (day != null) {
                            val inStreak = day in streakDays
                            val isToday = day == today
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(if (inStreak) colors.accent else Color.Transparent)
                                    .then(if (isToday && !inStreak) Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        inStreak -> colors.hero
                                        day.isAfter(today) -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
                repeat(7 - week.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}
