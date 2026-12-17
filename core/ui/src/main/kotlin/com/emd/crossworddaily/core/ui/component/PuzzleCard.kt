package com.emd.crossworddaily.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import com.emd.crossworddaily.core.data.model.PuzzleSummary
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.ui.R

/** Colour coding used wherever a difficulty is shown. */
fun Difficulty.color(): Color = when (this) {
    Difficulty.EASY -> Color(0xFF2E7D32)
    Difficulty.MEDIUM -> Color(0xFFEF6C00)
    Difficulty.HARD -> Color(0xFFC62828)
}

fun Difficulty.label(): String = name.lowercase().replaceFirstChar { it.uppercase() }

/** "Not started", "In progress · 3:12" or "Solved in 4:05". */
fun PuzzleSummary.statusText(): String = when (status) {
    PuzzleStatus.NOT_STARTED -> "Not started"
    PuzzleStatus.IN_PROGRESS -> "In progress · ${formatElapsed(elapsedMillis)}"
    PuzzleStatus.SOLVED -> "Solved in ${formatElapsed(elapsedMillis)}"
}

/** A tappable puzzle: difficulty, size hint, title and the player's status. */
@Composable
fun PuzzleCard(
    puzzle: PuzzleSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = puzzle.difficulty.label(),
    subtitle: String? = null,
) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth().testTag("puzzle-${puzzle.id}")) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.size(12.dp).background(puzzle.difficulty.color(), CircleShape))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall)
                Text(
                    puzzle.statusText(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (puzzle.status == PuzzleStatus.SOLVED) {
                Icon(
                    painterResource(R.drawable.ic_check_circle),
                    contentDescription = "Solved",
                    tint = Difficulty.EASY.color(),
                )
            }
        }
    }
}
