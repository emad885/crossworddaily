package com.emd.crossworddaily.feature.archive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emd.crossworddaily.core.data.model.CategorySummary
import com.emd.crossworddaily.core.ui.R
import com.emd.crossworddaily.core.ui.component.PuzzleCard
import com.emd.crossworddaily.core.ui.component.label
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DAY_FORMAT = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.getDefault())

@Composable
internal fun ArchiveRoute(
    onPuzzleClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    bannerAd: @Composable () -> Unit,
    viewModel: ArchiveViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ArchiveScreen(state, onPuzzleClick, onCategoryClick, bannerAd)
}

@Composable
fun ArchiveScreen(
    state: ArchiveUiState,
    onPuzzleClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    bannerAd: @Composable () -> Unit = {},
) {
    Column(Modifier.fillMaxSize()) {
        if (state.loading) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                Modifier.weight(1f).testTag("archive"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { Text("Archive", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
                if (state.categories.isNotEmpty()) {
                    item { SectionTitle("Themed packs") }
                    items(state.categories, key = { "cat-${it.category.id}" }) { category ->
                        CategoryCard(category, onClick = { onCategoryClick(category.category.id) })
                    }
                }
                item { SectionTitle("Past daily puzzles") }
                if (state.days.isEmpty()) item { Text("Solved and missed daily puzzles will appear here.") }
                state.days.forEach { (date, puzzles) ->
                    item(key = "day-$date") {
                        Text(date.format(DAY_FORMAT), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                    }
                    items(puzzles, key = { it.id }) { puzzle ->
                        PuzzleCard(puzzle, onClick = { onPuzzleClick(puzzle.id) })
                    }
                }
            }
        }
        bannerAd()
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 12.dp))
}

@Composable
private fun CategoryCard(summary: CategorySummary, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth().testTag("category-${summary.category.id}")) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(summary.category.emoji, style = MaterialTheme.typography.headlineMedium)
            Column(Modifier.weight(1f)) {
                Text(summary.category.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(summary.category.description, style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(
                    progress = { if (summary.total == 0) 0f else summary.solved.toFloat() / summary.total },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
            Text("${summary.solved}/${summary.total}", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun CategoryRoute(onPuzzleClick: (String) -> Unit, onBack: () -> Unit, viewModel: CategoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CategoryScreen(state, onPuzzleClick, onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(state: CategoryUiState, onPuzzleClick: (String) -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${state.category.emoji} ${state.category.title}") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { Text(state.category.description, style = MaterialTheme.typography.bodyLarge) }
            items(state.puzzles, key = { it.id }) { puzzle ->
                PuzzleCard(puzzle, onClick = { onPuzzleClick(puzzle.id) }, title = puzzle.title, subtitle = puzzle.difficulty.label())
            }
        }
    }
}
