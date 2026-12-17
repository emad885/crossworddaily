package com.emd.crossworddaily.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emd.crossworddaily.core.data.model.CategorySummary
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme

private fun CategorySummary.progress() = if (total == 0) 0f else solved.toFloat() / total

/** A tall, colourful tile for a themed pack, for horizontal carousels. */
@Composable
fun PackTile(summary: CategorySummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val category = summary.category
    AppCard(
        onClick = onClick,
        modifier = modifier.width(164.dp).testTag("category-${category.id}"),
        color = CrosswordTheme.colors.card,
        contentPadding = PaddingValues(16.dp),
        elevation = 8.dp,
    ) {
        IconTile(color = category.wash(), size = 56.dp, shape = CircleShape) {
            Text(category.emoji, style = MaterialTheme.typography.headlineSmall)
        }
        Spacer(Modifier.height(14.dp))
        Text(category.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            "${summary.solved}/${summary.total} solved",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        ProgressBar(summary.progress(), color = category.accent(), track = category.wash())
    }
}

/** A full-width card for a themed pack: emoji, name, description and progress. */
@Composable
fun PackCard(summary: CategorySummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val category = summary.category
    AppCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().testTag("category-${category.id}"),
        shape = MaterialTheme.shapes.medium,
        elevation = 6.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconTile(color = category.wash(), size = 56.dp) {
                Text(category.emoji, style = MaterialTheme.typography.headlineSmall)
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(category.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Pill("${summary.solved}/${summary.total}", color = category.wash())
                }
                Text(
                    category.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))
                ProgressBar(summary.progress(), color = category.accent(), track = category.wash())
            }
        }
    }
}
