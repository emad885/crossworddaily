package com.emd.crossworddaily.feature.archive

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import com.emd.crossworddaily.core.data.model.PuzzleSummary
import com.emd.crossworddaily.core.ui.R
import com.emd.crossworddaily.core.ui.component.AppCard
import com.emd.crossworddaily.core.ui.component.CircleIconButton
import com.emd.crossworddaily.core.ui.component.Eyebrow
import com.emd.crossworddaily.core.ui.component.IconTile
import com.emd.crossworddaily.core.ui.component.PackCard
import com.emd.crossworddaily.core.ui.component.ProgressBar
import com.emd.crossworddaily.core.ui.component.PuzzleCard
import com.emd.crossworddaily.core.ui.component.ScreenHeader
import com.emd.crossworddaily.core.ui.component.ScreenPadding
import com.emd.crossworddaily.core.ui.component.SectionHeader
import com.emd.crossworddaily.core.ui.component.StatusBadge
import com.emd.crossworddaily.core.ui.component.accent
import com.emd.crossworddaily.core.ui.component.color
import com.emd.crossworddaily.core.ui.component.entrance
import com.emd.crossworddaily.core.ui.component.label
import com.emd.crossworddaily.core.ui.component.pressScale
import com.emd.crossworddaily.core.ui.component.statusText
import com.emd.crossworddaily.core.ui.component.wash
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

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

/** Full-width rows in a grid that becomes two columns on tablets. */
private val FullSpan: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

@Composable
fun ArchiveScreen(
    state: ArchiveUiState,
    onPuzzleClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    bannerAd: @Composable () -> Unit = {},
) {
    Column(Modifier.fillMaxSize()) {
        if (state.loading) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurface) }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 340.dp),
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("archive"),
                contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = FullSpan) {
                    ScreenHeader("Archive", eyebrow = "Every puzzle, any time", modifier = Modifier.statusBarsPadding().padding(top = 20.dp).entrance(0))
                }
                if (state.categories.isNotEmpty()) {
                    item(span = FullSpan) { SectionHeader("Themed packs", Modifier.entrance(1)) }
                    itemsIndexed(state.categories, key = { _, it -> "cat-${it.category.id}" }) { index, category ->
                        PackCard(category, onClick = { onCategoryClick(category.category.id) }, modifier = Modifier.entrance(2 + index))
                    }
                }
                item(span = FullSpan) { SectionHeader("Past daily puzzles", Modifier.padding(top = 8.dp)) }
                if (state.days.isEmpty()) {
                    item(span = FullSpan) {
                        Text(
                            "Solved and missed daily puzzles will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                itemsIndexed(state.days, key = { _, day -> "day-${day.first}" }) { _, (date, puzzles) ->
                    DayCard(date, puzzles, onPuzzleClick)
                }
            }
        }
        bannerAd()
    }
}

/** One past day: the date, and a chip per difficulty showing its status. */
@Composable
private fun DayCard(date: LocalDate, puzzles: List<PuzzleSummary>, onPuzzleClick: (String) -> Unit) {
    AppCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, elevation = 6.dp, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.width(56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Eyebrow(date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()))
                Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.headlineLarge)
                Text(
                    date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                puzzles.forEach { puzzle -> DifficultyChip(puzzle, onClick = { onPuzzleClick(puzzle.id) }, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DifficultyChip(puzzle: PuzzleSummary, onClick: () -> Unit, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .pressScale(interaction)
            .clip(RoundedCornerShape(16.dp))
            .background(puzzle.difficulty.color().copy(alpha = 0.10f))
            .clickable(interaction, ripple(), role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "${puzzle.difficulty.label()}, ${puzzle.statusText()}" }
            .padding(vertical = 10.dp)
            .testTag("puzzle-${puzzle.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StatusBadge(puzzle.status)
        Text(puzzle.difficulty.label(), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun CategoryRoute(onPuzzleClick: (String) -> Unit, onBack: () -> Unit, viewModel: CategoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CategoryScreen(state, onPuzzleClick, onBack)
}

/** A themed pack: a coloured header with progress, then its puzzles. */
@Composable
fun CategoryScreen(state: CategoryUiState, onPuzzleClick: (String) -> Unit, onBack: () -> Unit) {
    val category = state.category
    val solved = state.puzzles.count { it.status == PuzzleStatus.SOLVED }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 340.dp),
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = FullSpan) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                    .background(category.wash())
                    .statusBarsPadding()
                    .padding(start = ScreenPadding, end = ScreenPadding, top = 8.dp, bottom = 28.dp),
            ) {
                CircleIconButton(R.drawable.ic_arrow_back, contentDescription = "Back", onClick = onBack)
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    IconTile(color = CrosswordTheme.colors.card, size = 72.dp, shape = RoundedCornerShape(24.dp)) {
                        Text(category.emoji, style = MaterialTheme.typography.displaySmall)
                    }
                    Column(Modifier.weight(1f)) {
                        Eyebrow("Themed pack", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(category.title, style = MaterialTheme.typography.headlineLarge)
                        Text(category.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (state.puzzles.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ProgressBar(
                            solved.toFloat() / state.puzzles.size,
                            Modifier.weight(1f),
                            color = category.accent(),
                            track = CrosswordTheme.colors.card,
                            height = 8.dp,
                        )
                        Text("$solved of ${state.puzzles.size} solved", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        itemsIndexed(state.puzzles, key = { _, it -> it.id }) { index, puzzle ->
            Box(Modifier.padding(horizontal = ScreenPadding).entrance(index)) {
                // The pack's name is already in the header, so "Animals · Easy 1" becomes "Easy 1".
                PuzzleCard(puzzle, onClick = { onPuzzleClick(puzzle.id) }, title = puzzle.title.substringAfter(" · "))
            }
        }
    }
}

