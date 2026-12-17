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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
        LazyColumn(
            Modifier.weight(1f).testTag("stats"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text("Statistics", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
            if (stats != null) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BigStat("🔥 ${stats.currentStreak}", "Current streak", Modifier.weight(1f))
                        BigStat("🏆 ${stats.bestStreak}", "Best streak", Modifier.weight(1f))
                        BigStat("${stats.totalSolved}", "Solved", Modifier.weight(1f))
                    }
                }
                item { StreakCalendar(state.today, stats.streakDays) }
                item { Text("By difficulty", style = MaterialTheme.typography.titleLarge) }
                Difficulty.entries.forEach { difficulty ->
                    val d = stats.byDifficulty.getValue(difficulty)
                    item(key = difficulty.name) {
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.padding(end = 12.dp).background(difficulty.color(), RoundedCornerShape(50)).padding(6.dp))
                                Text(difficulty.label(), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${d.solved} solved")
                                    Text(
                                        if (d.solved == 0) "—" else "Avg ${formatElapsed(d.averageMillis!!)} · Best ${formatElapsed(d.bestMillis!!)}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Text(
                        "Average hints per puzzle: ${"%.1f".format(stats.averageHints)}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                item {
                    Text(
                        "A day counts towards your streak when you solve one of that day's puzzles on the day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        bannerAd()
    }
}

@Composable
private fun BigStat(value: String, label: String, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** This month as a grid; days that count towards the streak are filled in. */
@Composable
private fun StreakCalendar(today: LocalDate, streakDays: Set<LocalDate>) {
    val month = YearMonth.from(today)
    val leadingBlanks = month.atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value
    val cells = List(leadingBlanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())), style = MaterialTheme.typography.titleMedium)
            Row {
                DayOfWeek.entries.forEach {
                    Text(
                        it.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            cells.chunked(7).forEach { week ->
                Row {
                    week.forEach { day ->
                        Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                            if (day != null) {
                                val inStreak = day in streakDays
                                Box(
                                    Modifier.fillMaxSize().background(
                                        if (inStreak) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        RoundedCornerShape(50),
                                    ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        day.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (day == today) FontWeight.Bold else FontWeight.Normal,
                                        color = if (inStreak) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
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
}
