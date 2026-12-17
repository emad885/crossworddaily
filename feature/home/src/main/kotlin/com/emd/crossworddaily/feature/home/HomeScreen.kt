package com.emd.crossworddaily.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emd.crossworddaily.core.data.model.CategorySummary
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.ui.component.PuzzleCard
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
    TodayScreen(state, onPuzzleClick, onCategoryClick, bannerAd)
}

private val DAY_FORMAT = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())

@Composable
fun TodayScreen(
    state: HomeUiState,
    onPuzzleClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    bannerAd: @Composable () -> Unit = {},
) {
    Column(Modifier.fillMaxSize()) {
        if (state.loading) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).testTag("today"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Today", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text(state.today.format(DAY_FORMAT), style = MaterialTheme.typography.bodyLarge)
                        }
                        AssistChip(
                            onClick = {},
                            label = { Text(if (state.streak > 0) "🔥 ${state.streak} day streak" else "Start a streak") },
                            modifier = Modifier.testTag("streak"),
                        )
                    }
                }
                state.olderDate?.let { date ->
                    item {
                        Text(
                            "Today's puzzles aren't ready yet. Here are the latest, from ${date.format(DAY_FORMAT)}.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                if (state.puzzles.isEmpty()) {
                    item { Text("No daily puzzles yet. Check back soon!") }
                }
                items(state.puzzles, key = { it.id }) { puzzle ->
                    PuzzleCard(
                        puzzle = puzzle,
                        onClick = { onPuzzleClick(puzzle.id) },
                        subtitle = when (puzzle.difficulty) {
                            Difficulty.EASY -> "Quick 5×5 mini"
                            Difficulty.MEDIUM -> "9×9 · about 10 minutes"
                            Difficulty.HARD -> "13×13 · a real challenge"
                        },
                    )
                }
                if (state.categories.isNotEmpty()) {
                    item {
                        Text(
                            "Themed packs",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(state.categories, key = { it.category.id }) { category ->
                                CategoryTile(category, onClick = { onCategoryClick(category.category.id) })
                            }
                        }
                    }
                }
            }
        }
        bannerAd()
    }
}

@Composable
private fun CategoryTile(summary: CategorySummary, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.width(150.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(summary.category.emoji, style = MaterialTheme.typography.headlineMedium)
            Text(summary.category.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text("${summary.solved}/${summary.total} solved", style = MaterialTheme.typography.bodySmall)
        }
    }
}

