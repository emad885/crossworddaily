package com.emd.crossworddaily.feature.puzzle

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emd.crossworddaily.core.puzzle.Clue
import com.emd.crossworddaily.core.ui.R
import com.emd.crossworddaily.core.ui.component.Eyebrow
import com.emd.crossworddaily.core.ui.component.softShadow
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme

/**
 * The current clue, shown just above the keyboard where the player's eyes are.
 * Arrows move between clues; tapping the clue switches across/down. The text slides
 * up for the next clue and down for the previous one.
 */
@Composable
fun ClueBar(
    clue: Clue,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CrosswordTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .softShadow(shape, 10.dp)
            .clip(shape)
            .background(colors.hero)
            .heightIn(min = 72.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = "Previous clue", tint = colors.onHeroMuted)
        }
        AnimatedContent(
            targetState = clue,
            transitionSpec = {
                val forward = compareValuesBy(initialState, targetState, { it.direction }, { it.number }) < 0
                val sign = if (forward) 1 else -1
                (slideInVertically(tween(260)) { sign * it / 3 } + fadeIn(tween(220)))
                    .togetherWith(slideOutVertically(tween(200)) { -sign * it / 3 } + fadeOut(tween(150)))
            },
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onToggleDirection)
                .semantics { onClick(label = "Switch direction", action = null) }
                .padding(vertical = 10.dp)
                .testTag("clue-bar"),
            label = "clue",
        ) { shown ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Eyebrow(shown.label, color = colors.accent)
                    Eyebrow("· ${shown.length} letters", color = colors.onHeroMuted)
                    Icon(
                        painterResource(R.drawable.ic_swap),
                        contentDescription = null,
                        tint = colors.onHeroMuted,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Text(
                    text = shown.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onHero,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onNext) {
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = "Next clue", tint = colors.onHeroMuted)
        }
    }
}
