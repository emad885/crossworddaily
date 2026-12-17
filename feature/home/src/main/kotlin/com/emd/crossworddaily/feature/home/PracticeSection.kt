package com.emd.crossworddaily.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.emd.crossworddaily.core.data.PracticeState
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.puzzle.fill.PracticeBuilder
import com.emd.crossworddaily.core.ui.component.AppCard
import com.emd.crossworddaily.core.ui.component.IconTile
import com.emd.crossworddaily.core.ui.component.MiniGridArt
import com.emd.crossworddaily.core.ui.component.SectionHeader
import com.emd.crossworddaily.core.ui.component.color
import com.emd.crossworddaily.core.ui.component.label
import com.emd.crossworddaily.core.ui.component.pressScale
import com.emd.crossworddaily.core.ui.component.softColor
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme

/**
 * Endless practice: one row per difficulty with Play (or Resume plus New when a practice
 * puzzle is unfinished). Puzzles are built on the phone, so there's always another one.
 */
@Composable
internal fun PracticeSection(
    practice: PracticeState,
    building: Difficulty?,
    failed: Boolean,
    onNew: (Difficulty) -> Unit,
    onResume: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader("Endless practice", trailing = practice.solved.takeIf { it > 0 }?.let { "$it solved" })
        AppCard(Modifier.fillMaxWidth().testTag("practice")) {
            Text(
                "Fresh puzzles built on your phone, whenever you want one. Practice doesn't affect your streak.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PracticeBuilder.difficulties.forEach { difficulty ->
                HorizontalDivider(Modifier.padding(vertical = 14.dp), color = CrosswordTheme.colors.hairline)
                PracticeRow(
                    difficulty = difficulty,
                    unfinishedId = practice.unfinished[difficulty]?.id,
                    building = building == difficulty,
                    enabled = building == null,
                    onNew = { onNew(difficulty) },
                    onResume = onResume,
                )
            }
            AnimatedVisibility(failed) {
                Text(
                    "Couldn't build a puzzle just now. Please try again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun PracticeRow(
    difficulty: Difficulty,
    unfinishedId: String?,
    building: Boolean,
    enabled: Boolean,
    onNew: () -> Unit,
    onResume: (String) -> Unit,
) {
    val size = PracticeBuilder.sizeOf(difficulty)
    Row(
        Modifier.fillMaxWidth().testTag("practice-${difficulty.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconTile(color = difficulty.softColor(), size = 48.dp) {
            MiniGridArt(size = size, seed = size * 7, modifier = Modifier.size(28.dp), filled = if (unfinishedId != null) 0.5f else 0f, fillColor = difficulty.color())
        }
        Column(Modifier.weight(1f)) {
            Text(difficulty.label(), style = MaterialTheme.typography.titleMedium)
            Text(
                when {
                    unfinishedId != null -> "$size×$size · in progress"
                    difficulty == Difficulty.EASY -> "$size×$size · quick and friendly"
                    else -> "$size×$size · trickier clues"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        when {
            building -> Box(Modifier.size(width = 72.dp, height = 40.dp), Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.onSurface)
            }
            unfinishedId != null -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallAction("New", filled = false, enabled = enabled, onClick = onNew)
                SmallAction("Resume", filled = true, enabled = enabled, onClick = { onResume(unfinishedId) })
            }
            else -> SmallAction("Play", filled = true, enabled = enabled, onClick = onNew)
        }
    }
}

/** A compact pill button for rows: ink-filled or outlined. */
@Composable
private fun SmallAction(text: String, filled: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val ink = MaterialTheme.colorScheme.onSurface
    val shape = CircleShape
    Box(
        Modifier
            .pressScale(interaction)
            .height(40.dp)
            .widthIn(min = 64.dp)
            .clip(shape)
            .then(if (filled) Modifier.background(ink) else Modifier.border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, shape))
            .clickable(interaction, ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (filled) MaterialTheme.colorScheme.surface else ink,
        )
    }
}
