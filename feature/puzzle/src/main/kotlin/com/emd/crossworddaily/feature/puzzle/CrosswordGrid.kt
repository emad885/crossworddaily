package com.emd.crossworddaily.feature.puzzle

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import com.emd.crossworddaily.core.ui.component.softShadow
import com.emd.crossworddaily.core.ui.theme.BodyFont
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.emd.crossworddaily.core.puzzle.Cell
import com.emd.crossworddaily.core.puzzle.Direction
import com.emd.crossworddaily.core.puzzle.PlayState
import com.emd.crossworddaily.core.puzzle.Position
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme

/**
 * Draws the grid as one small composable per square, sized to fit the space available.
 *
 * One composable per square (rather than drawing on a Canvas) gives each square its own
 * accessibility description for screen readers and a test tag for UI tests, at a size
 * (up to 15×15 = 225 squares) Compose handles easily.
 */
@Composable
fun CrosswordGrid(
    game: PlayState,
    onCellTapped: (Position) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grid = game.puzzle.grid
    val colors = CrosswordTheme.gridColors
    val wordCells = game.currentClue.cells.toSet()

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val frame = 6.dp // ink frame around the grid
        val cellSize = min((maxWidth - frame * 2) / grid.width, (maxHeight - frame * 2) / grid.height)
        val shape = RoundedCornerShape(14.dp)
        Column(
            Modifier
                .softShadow(shape, 16.dp)
                .clip(shape)
                .background(colors.block)
                .padding(frame)
                .clip(RoundedCornerShape(8.dp)),
        ) {
            for (row in 0 until grid.height) {
                Row {
                    for (col in 0 until grid.width) {
                        val position = Position(row, col)
                        GridSquare(
                            game = game,
                            position = position,
                            highlight = when (position) {
                                game.cursor -> Highlight.CURSOR
                                in wordCells -> Highlight.WORD
                                else -> Highlight.NONE
                            },
                            size = cellSize,
                            onClick = { onCellTapped(position) },
                        )
                    }
                }
            }
        }
    }
}

private enum class Highlight { NONE, WORD, CURSOR }

@Composable
private fun GridSquare(
    game: PlayState,
    position: Position,
    highlight: Highlight,
    size: Dp,
    onClick: () -> Unit,
) {
    val colors = CrosswordTheme.gridColors
    val tag = "cell-${position.row}-${position.col}"
    val cell = game.puzzle.grid[position]
    if (cell !is Cell.Letter) {
        Box(Modifier.size(size).background(colors.block).testTag(tag))
        return
    }

    val entry = game.entries[position]
    val isRevealed = position in game.revealed
    val isWrong = position in game.markedWrong
    val density = LocalDensity.current
    val background by animateColorAsState(
        when (highlight) {
            Highlight.CURSOR -> colors.cursor
            Highlight.WORD -> colors.wordHighlight
            Highlight.NONE -> colors.cell
        },
        tween(140),
        label = "cell",
    )
    Box(
        modifier = Modifier
            .size(size)
            .background(background)
            .border(0.5.dp, colors.gridLine.copy(alpha = 0.7f))
            .drawBehind {
                if (isRevealed) { // small triangle in the top-right corner
                    val corner = this.size.width * 0.3f
                    drawPath(
                        Path().apply {
                            moveTo(this@drawBehind.size.width - corner, 0f)
                            lineTo(this@drawBehind.size.width, 0f)
                            lineTo(this@drawBehind.size.width, corner)
                            close()
                        },
                        colors.revealed,
                    )
                }
                if (isWrong) { // diagonal slash through the square
                    drawLine(colors.wrong, Offset(0f, this.size.height), Offset(this.size.width, 0f), strokeWidth = 1.5.dp.toPx())
                }
            }
            .testTag(tag)
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                selected = highlight == Highlight.CURSOR
                contentDescription = describe(game, position, entry) +
                    (if (isRevealed) ". Revealed" else "") + (if (isWrong) ". Marked wrong" else "")
            },
    ) {
        cell.number?.let { number ->
            Text(
                text = number.toString(),
                color = colors.number,
                fontFamily = BodyFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = with(density) { (size * 0.28f).toSp() },
                lineHeight = with(density) { (size * 0.28f).toSp() },
                modifier = Modifier.align(Alignment.TopStart).padding(start = size * 0.06f, top = size * 0.02f),
            )
        }
        // New letters pop in with a small spring; deleted ones shrink away.
        AnimatedContent(
            targetState = entry,
            transitionSpec = {
                (scaleIn(spring(dampingRatio = 0.45f, stiffness = 900f), initialScale = 0.4f) + fadeIn(tween(90)))
                    .togetherWith(scaleOut(tween(90), targetScale = 0.6f) + fadeOut(tween(90)))
            },
            modifier = Modifier.align(Alignment.Center).padding(top = size * 0.1f),
            label = "letter",
        ) { letter ->
            if (letter != null) {
                Text(
                    text = letter.toString(),
                    color = if (isWrong) colors.wrong else colors.letter,
                    fontFamily = BodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = with(density) { (size * 0.56f).toSp() },
                    lineHeight = with(density) { (size * 0.56f).toSp() },
                )
            }
        }
    }
}

/** What a screen reader says for a square, e.g. "1 Across, 1 Down. Row 1, column 1. T". */
private fun describe(game: PlayState, position: Position, entry: Char?): String {
    val clues = Direction.entries.mapNotNull { game.puzzle.clueAt(position, it)?.label }
    return "${clues.joinToString()}. Row ${position.row + 1}, column ${position.col + 1}. ${entry ?: "Empty"}"
}
