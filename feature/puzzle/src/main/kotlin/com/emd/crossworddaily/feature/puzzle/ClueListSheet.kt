package com.emd.crossworddaily.feature.puzzle

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.emd.crossworddaily.core.puzzle.Clue
import com.emd.crossworddaily.core.puzzle.PlayState

/** All clues in a bottom sheet (phones). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClueListSheet(game: PlayState, onClueSelected: (Clue) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        ClueList(game, onClueSelected, Modifier.testTag("clue-list"))
    }
}

/**
 * All clues, across then down. The current clue is highlighted (and kept in view);
 * answered clues are dimmed. Used in the sheet on phones and beside the grid on tablets.
 */
@Composable
fun ClueList(game: PlayState, onClueSelected: (Clue) -> Unit, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val sections = listOf("Across" to game.puzzle.acrossClues, "Down" to game.puzzle.downClues)
    // Index of the current clue in the list (each section adds a heading row).
    val currentIndex = run {
        var index = 0
        for ((_, clues) in sections) {
            index++ // heading
            val i = clues.indexOf(game.currentClue)
            if (i >= 0) return@run index + i
            index += clues.size
        }
        0
    }
    LaunchedEffect(currentIndex) {
        val visible = listState.layoutInfo.visibleItemsInfo.map { it.index }
        if (currentIndex !in visible) listState.animateScrollToItem(maxOf(0, currentIndex - 1))
    }
    LazyColumn(modifier, state = listState) {
        for ((heading, clues) in sections) {
            item(key = heading) {
                Text(
                    heading,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp),
                )
            }
            items(clues, key = { it.label }) { clue ->
                val current = clue == game.currentClue
                val answered = clue.cells.all { it in game.entries }
                val background by animateColorAsState(
                    if (current) CrosswordTheme.colors.accentSoft else Color.Transparent,
                    tween(200),
                    label = "clueRow",
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(background)
                        .clickable { onClueSelected(clue) }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                ) {
                    val alpha = if (answered && !current) 0.45f else 1f
                    Text(
                        clue.number.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        color = (if (current) MaterialTheme.colorScheme.onSurface else CrosswordTheme.colors.accent).copy(alpha = alpha),
                        modifier = Modifier.width(34.dp),
                    )
                    Text(
                        clue.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "(${clue.length})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}
