package com.emd.crossworddaily.feature.puzzle

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.dp
import com.emd.crossworddaily.core.data.HintBalance
import com.emd.crossworddaily.core.data.HintRepository

/** Hint options. Checks are free; reveals show their cost and are disabled if unaffordable. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HintSheet(
    balance: HintBalance,
    actions: PuzzleActions,
    canWatchAdForHints: Boolean,
    onDismiss: () -> Unit,
) {
    fun run(action: () -> Unit): () -> Unit = {
        action()
        onDismiss()
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp).testTag("hint-sheet")) {
            Text(
                if (balance.unlimited) "Unlimited hints (Premium)" else "${balance.tokens} reveal hint${if (balance.tokens == 1) "" else "s"} left today",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            HintRow("Check square", "Free", enabled = true, run(actions.onCheckSquare))
            HintRow("Check word", "Free", enabled = true, run(actions.onCheckWord))
            HintRow("Check puzzle", "Free", enabled = true, run(actions.onCheckPuzzle))
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            val squareCost = HintRepository.REVEAL_SQUARE_COST
            val wordCost = HintRepository.REVEAL_WORD_COST
            HintRow("Reveal square", costLabel(squareCost, balance), balance.canAfford(squareCost), run(actions.onRevealSquare))
            HintRow("Reveal word", costLabel(wordCost, balance), balance.canAfford(wordCost), run(actions.onRevealWord))
            if (canWatchAdForHints && !balance.unlimited) {
                TextButton(onClick = run(actions.onWatchAdForHints), modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text("Watch a short ad for ${HintRepository.REWARDED_AD_TOKENS} more hints")
                }
            }
        }
    }
}

private fun costLabel(cost: Int, balance: HintBalance) =
    if (balance.unlimited) "Unlimited" else "$cost hint${if (cost == 1) "" else "s"}"

@Composable
private fun HintRow(title: String, cost: String, enabled: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        trailingContent = { Text(cost, style = MaterialTheme.typography.labelLarge) },
        colors = ListItemDefaults.colors(),
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("hint-$title"),
    )
}
