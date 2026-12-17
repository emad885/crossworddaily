package com.emd.crossworddaily.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import com.emd.crossworddaily.core.data.model.PuzzleSummary
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.ui.R
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme

/** Colour coding used wherever a difficulty is shown: sage, ochre, terracotta. */
@Composable
@ReadOnlyComposable
fun Difficulty.color(): Color = when (this) {
    Difficulty.EASY -> CrosswordTheme.colors.easy
    Difficulty.MEDIUM -> CrosswordTheme.colors.medium
    Difficulty.HARD -> CrosswordTheme.colors.hard
}

/** A pale wash of the difficulty colour, for tile backgrounds. */
@Composable
@ReadOnlyComposable
fun Difficulty.softColor(): Color = color().copy(alpha = 0.16f)

fun Difficulty.label(): String = name.lowercase().replaceFirstChar { it.uppercase() }

/** Grid size of daily puzzles, used for artwork and descriptions. */
fun Difficulty.gridSize(): Int = when (this) {
    Difficulty.EASY -> 5
    Difficulty.MEDIUM -> 9
    Difficulty.HARD -> 13
}

/** "Not started", "In progress · 3:12" or "Solved in 4:05". */
fun PuzzleSummary.statusText(): String = when (status) {
    PuzzleStatus.NOT_STARTED -> "Not started"
    PuzzleStatus.IN_PROGRESS -> "In progress · ${formatElapsed(elapsedMillis)}"
    PuzzleStatus.SOLVED -> "Solved in ${formatElapsed(elapsedMillis)}"
}

/** A compact tappable puzzle row: artwork, title, status, and a status badge. */
@Composable
fun PuzzleCard(
    puzzle: PuzzleSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = puzzle.difficulty.label(),
    subtitle: String? = null,
) {
    AppCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().testTag("puzzle-${puzzle.id}"),
        shape = MaterialTheme.shapes.medium,
        elevation = 6.dp,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconTile(color = puzzle.difficulty.softColor(), size = 52.dp) {
                MiniGridArt(
                    size = 5,
                    seed = puzzle.id.hashCode(),
                    modifier = Modifier.size(34.dp),
                    block = puzzle.difficulty.color(),
                    cell = CrosswordTheme.colors.card,
                    filled = if (puzzle.status == PuzzleStatus.SOLVED) 1f else 0f,
                    fillColor = puzzle.difficulty.color().copy(alpha = 0.45f),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(puzzle.statusText(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusBadge(puzzle.status)
        }
    }
}

/**
 * A large card for one of today's puzzles: a mini-grid illustration, the difficulty
 * in serif type, what to expect, and a clear call to action.
 */
@Composable
fun DailyPuzzleCard(
    puzzle: PuzzleSummary,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = puzzle.difficulty.color()
    AppCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().testTag("puzzle-${puzzle.id}"),
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                Modifier.size(84.dp).clip(RoundedCornerShape(20.dp)).background(puzzle.difficulty.softColor()),
                contentAlignment = Alignment.Center,
            ) {
                MiniGridArt(
                    size = puzzle.difficulty.gridSize().coerceAtMost(7),
                    seed = puzzle.difficulty.ordinal + 3,
                    modifier = Modifier.size(58.dp),
                    block = accent,
                    cell = CrosswordTheme.colors.card,
                    filled = when (puzzle.status) {
                        PuzzleStatus.SOLVED -> 1f
                        PuzzleStatus.IN_PROGRESS -> 0.4f
                        PuzzleStatus.NOT_STARTED -> 0f
                    },
                    fillColor = accent.copy(alpha = 0.45f),
                )
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
                    Eyebrow(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(2.dp))
                Text(puzzle.difficulty.label(), style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(puzzle.statusText(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusBadge(puzzle.status, large = true)
        }
    }
}

/** Solved: a green check medal. In progress: a gold ring. Otherwise: an ink play button. */
@Composable
fun StatusBadge(status: PuzzleStatus, large: Boolean = false) {
    val size = if (large) 44.dp else 36.dp
    when (status) {
        PuzzleStatus.SOLVED -> Box(
            Modifier.size(size).clip(CircleShape).background(CrosswordTheme.colors.success),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = "Solved", tint = Color.White, modifier = Modifier.size(size * 0.5f))
        }
        PuzzleStatus.IN_PROGRESS -> ProgressRing(progress = 0.5f, size = size, stroke = 4.dp) {
            Icon(painterResource(R.drawable.ic_play), contentDescription = "Continue", modifier = Modifier.size(size * 0.45f))
        }
        PuzzleStatus.NOT_STARTED -> Box(
            Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_play),
                contentDescription = "Play",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(size * 0.5f).padding(start = 2.dp),
            )
        }
    }
}
