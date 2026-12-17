package com.emd.crossworddaily.feature.puzzle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.emd.crossworddaily.core.puzzle.Clue
import com.emd.crossworddaily.core.ui.component.formatElapsed

/**
 * Shown when the puzzle is solved: time, hints, a share button, and every answer with its
 * explanation, which is where players learn the words they didn't know.
 */
@Composable
fun CompletionContent(
    title: String,
    elapsedMillis: Long,
    hintsUsed: Int,
    clues: List<Clue>,
    onShare: () -> Unit,
    onViewGrid: () -> Unit,
    onDone: () -> Unit,
) {
    Surface(Modifier.fillMaxSize().testTag("completion")) {
        LazyColumn(
            Modifier.fillMaxSize().navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("🎉", style = MaterialTheme.typography.displayMedium)
                    Text("Solved!", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text(title, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        Stat(label = "Time", value = formatElapsed(elapsedMillis))
                        Stat(label = "Hints", value = hintsUsed.toString())
                    }
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = onShare, modifier = Modifier.fillMaxWidth()) { Text("Share result") }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = onViewGrid, modifier = Modifier.weight(1f)) { Text("View grid") }
                        OutlinedButton(onClick = onDone, modifier = Modifier.weight(1f)) { Text("Done") }
                    }
                }
            }
            item {
                Text(
                    "Answers explained",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
            items(clues, key = { it.label }) { clue ->
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("${clue.label} · ${clue.answer}", fontWeight = FontWeight.Bold)
                        Text(clue.text, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            clue.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
            item { TextButton(onClick = onDone, modifier = Modifier.padding(16.dp)) { Text("Back") } }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}
