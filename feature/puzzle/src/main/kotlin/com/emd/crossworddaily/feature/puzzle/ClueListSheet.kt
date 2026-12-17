package com.emd.crossworddaily.feature.puzzle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.emd.crossworddaily.core.puzzle.Clue
import com.emd.crossworddaily.core.puzzle.PlayState

/** All clues, across then down. The current clue is highlighted; answered clues are dimmed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClueListSheet(game: PlayState, onClueSelected: (Clue) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(Modifier.testTag("clue-list")) {
            for ((heading, clues) in listOf("Across" to game.puzzle.acrossClues, "Down" to game.puzzle.downClues)) {
                item(key = heading) {
                    Text(
                        heading,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
                    )
                }
                items(clues, key = { it.label }) { clue ->
                    val current = clue == game.currentClue
                    val answered = clue.cells.all { it in game.entries }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(if (current) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable { onClueSelected(clue) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        val alpha = if (answered && !current) 0.5f else 1f
                        Text(
                            clue.number.toString(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                            modifier = Modifier.width(36.dp),
                        )
                        Text(clue.text, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
                    }
                }
            }
        }
    }
}
