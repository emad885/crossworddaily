package com.emd.crossworddaily.feature.puzzle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.emd.crossworddaily.core.data.HintBalance
import com.emd.crossworddaily.core.data.HintRepository
import com.emd.crossworddaily.core.ui.R
import com.emd.crossworddaily.core.ui.component.AppCard
import com.emd.crossworddaily.core.ui.component.Eyebrow
import com.emd.crossworddaily.core.ui.component.IconTile
import com.emd.crossworddaily.core.ui.component.Pill
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme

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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            // Scrolls on short screens (phones in landscape).
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 20.dp).testTag("hint-sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Eyebrow("Hints")
            Text(
                if (balance.unlimited) "Unlimited hints (Premium)" else "${balance.tokens} reveal hint${if (balance.tokens == 1) "" else "s"} left today",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            HintRow("Check square", "Is this letter right?", R.drawable.ic_check_outline, "Free", enabled = true, run(actions.onCheckSquare))
            HintRow("Check word", "Mark wrong letters in this answer", R.drawable.ic_check_outline, "Free", enabled = true, run(actions.onCheckWord))
            HintRow("Check puzzle", "Mark every wrong letter", R.drawable.ic_check_outline, "Free", enabled = true, run(actions.onCheckPuzzle))
            val squareCost = HintRepository.REVEAL_SQUARE_COST
            val wordCost = HintRepository.REVEAL_WORD_COST
            HintRow("Reveal square", "Fill in the selected letter", R.drawable.ic_visibility, costLabel(squareCost, balance), balance.canAfford(squareCost), run(actions.onRevealSquare), paid = true)
            HintRow("Reveal word", "Fill in the whole answer", R.drawable.ic_visibility, costLabel(wordCost, balance), balance.canAfford(wordCost), run(actions.onRevealWord), paid = true)
            if (canWatchAdForHints && !balance.unlimited) {
                AppCard(
                    onClick = run(actions.onWatchAdForHints),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    color = CrosswordTheme.colors.accentSoft,
                    border = false,
                    elevation = 0.dp,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        IconTile(color = CrosswordTheme.colors.accent, size = 44.dp) {
                            Icon(painterResource(R.drawable.ic_play), contentDescription = null, tint = CrosswordTheme.colors.hero)
                        }
                        Text(
                            "Watch a short ad for ${HintRepository.REWARDED_AD_TOKENS} more hints",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

private fun costLabel(cost: Int, balance: HintBalance) =
    if (balance.unlimited) "Unlimited" else "$cost hint${if (cost == 1) "" else "s"}"

@Composable
private fun HintRow(
    title: String,
    description: String,
    icon: Int,
    cost: String,
    enabled: Boolean,
    onClick: () -> Unit,
    paid: Boolean = false,
) {
    val colors = CrosswordTheme.colors
    AppCard(
        onClick = if (enabled) onClick else null,
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.45f).testTag("hint-$title"),
        shape = MaterialTheme.shapes.medium,
        elevation = 3.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconTile(color = if (paid) colors.accentSoft else colors.success.copy(alpha = 0.14f), size = 42.dp) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = if (paid) colors.accent else colors.success,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Pill(
                cost,
                color = if (paid) colors.accentSoft else MaterialTheme.colorScheme.surfaceContainer,
                contentColor = if (paid) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
