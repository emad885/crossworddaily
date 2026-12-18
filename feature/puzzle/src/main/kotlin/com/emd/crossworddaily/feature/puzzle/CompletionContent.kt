package com.emd.crossworddaily.feature.puzzle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.emd.crossworddaily.core.puzzle.Clue
import com.emd.crossworddaily.core.ui.R
import com.emd.crossworddaily.core.ui.component.AppCard
import com.emd.crossworddaily.core.ui.component.CenteredContent
import com.emd.crossworddaily.core.ui.component.Confetti
import com.emd.crossworddaily.core.ui.component.Eyebrow
import com.emd.crossworddaily.core.ui.component.PrimaryButton
import com.emd.crossworddaily.core.ui.component.ScreenPadding
import com.emd.crossworddaily.core.ui.component.SecondaryButton
import com.emd.crossworddaily.core.ui.component.SectionHeader
import com.emd.crossworddaily.core.ui.component.entrance
import com.emd.crossworddaily.core.ui.component.formatElapsed
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme

/**
 * Shown when the puzzle is solved: a celebration, time and hints, a share button, and
 * every answer with its explanation, which is where players learn the words they didn't know.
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
    /** Practice puzzles only: build another one. It replaces Share as the main action. */
    onNextPractice: (() -> Unit)? = null,
    buildingNext: Boolean = false,
    /** Dailies and packs: the next unsolved puzzle, e.g. "Medium", opened by [onNext]. */
    nextLabel: String? = null,
    onNext: (() -> Unit)? = null,
) {
    val colors = CrosswordTheme.colors
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).testTag("completion")) {
        CenteredContent(maxWidth = 640.dp) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(
                        Modifier.fillMaxWidth().statusBarsPadding().padding(top = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Medal()
                        Spacer(Modifier.height(20.dp))
                        Eyebrow(title, modifier = Modifier.entrance(1))
                        Text("Solved!", style = MaterialTheme.typography.displayMedium, modifier = Modifier.entrance(2))
                        Spacer(Modifier.height(20.dp))
                        Row(Modifier.fillMaxWidth().entrance(3), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatTile(R.drawable.ic_timer, formatElapsed(elapsedMillis), "Time", Modifier.weight(1f))
                            StatTile(R.drawable.ic_lightbulb, hintsUsed.toString(), if (hintsUsed == 1) "Hint" else "Hints", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(20.dp))
                        when {
                            onNextPractice != null -> PrimaryButton(
                                if (buildingNext) "Building…" else "Next practice puzzle",
                                onClick = onNextPractice,
                                enabled = !buildingNext,
                                icon = R.drawable.ic_play,
                                modifier = Modifier.fillMaxWidth().entrance(4),
                            )
                            onNext != null && nextLabel != null -> PrimaryButton(
                                "Next: $nextLabel",
                                onClick = onNext,
                                icon = R.drawable.ic_play,
                                modifier = Modifier.fillMaxWidth().entrance(4).testTag("next-puzzle"),
                            )
                            else -> PrimaryButton("Share result", onClick = onShare, icon = R.drawable.ic_share, modifier = Modifier.fillMaxWidth().entrance(4))
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth().entrance(5), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            // When "Next" took the main spot, Share moves down here (practice has nothing to share).
                            if (onNext != null && nextLabel != null && onNextPractice == null) {
                                SecondaryButton("Share", onClick = onShare, modifier = Modifier.weight(1f))
                            }
                            SecondaryButton("View grid", onClick = onViewGrid, modifier = Modifier.weight(1f))
                            SecondaryButton("Done", onClick = onDone, modifier = Modifier.weight(1f))
                        }
                    }
                }
                item { SectionHeader("Answers explained", Modifier.padding(top = 16.dp)) }
                itemsIndexed(clues, key = { _, clue -> clue.label }) { index, clue ->
                    AppCard(Modifier.fillMaxWidth().entrance(6 + index), shape = MaterialTheme.shapes.medium, elevation = 4.dp, contentPadding = PaddingValues(16.dp)) {
                        Eyebrow(clue.label)
                        Text(clue.answer, style = MaterialTheme.typography.headlineSmall, letterSpacing = 0.1.em)
                        Text(clue.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp))
                        Text(
                            clue.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                item {
                    SecondaryButton("Back", onClick = onDone, modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 8.dp))
                }
            }
        }
        Confetti(
            colors = listOf(colors.accent, colors.easy, colors.medium, colors.hard, MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** A gold medal with a trophy that springs into place. */
@Composable
private fun Medal() {
    val colors = CrosswordTheme.colors
    val scale = remember { Animatable(0.3f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f)) }
    Box(
        Modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .size(112.dp)
            .clip(CircleShape)
            .background(colors.accentSoft),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(84.dp).clip(CircleShape).background(colors.accent), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_trophy), contentDescription = null, tint = colors.hero, modifier = Modifier.size(44.dp))
        }
    }
}

@Composable
private fun StatTile(icon: Int, value: String, label: String, modifier: Modifier) {
    AppCard(modifier, shape = MaterialTheme.shapes.medium, elevation = 6.dp, contentPadding = PaddingValues(vertical = 18.dp, horizontal = 12.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(icon), contentDescription = null, tint = CrosswordTheme.colors.accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
