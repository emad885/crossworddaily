package com.emd.crossworddaily.feature.puzzle

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.emd.crossworddaily.core.ui.component.pressScale
import com.emd.crossworddaily.core.ui.component.softShadow
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emd.crossworddaily.core.ui.R

private val ROWS = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
private val KEY_GAP = 5.dp
private val KEY_HEIGHT = 54.dp

/**
 * An in-app A–Z keyboard. The system keyboard is a poor fit for crosswords: it covers
 * half the grid, shows suggestions and autocorrect, and its height varies by phone.
 * Every key is the same width, sized from the screen width, like a phone keyboard.
 */
@Composable
fun CrosswordKeyboard(
    onLetter: (Char) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    fun tap(action: () -> Unit) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        action()
    }

    Box(modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.navigationBarsPadding().padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 10.dp)) {
            val keyWidth = (maxWidth - KEY_GAP * 9) / 10
            Column(verticalArrangement = Arrangement.spacedBy(KEY_GAP)) {
                ROWS.forEachIndexed { index, letters ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(KEY_GAP, Alignment.CenterHorizontally),
                    ) {
                        letters.forEach { letter ->
                            Key(width = keyWidth, testTag = "key-$letter", onClick = { tap { onLetter(letter) } }) { color ->
                                Text(letter.toString(), style = MaterialTheme.typography.titleLarge, color = color)
                            }
                        }
                        if (index == ROWS.lastIndex) {
                            Key(width = keyWidth * 1.5f + KEY_GAP, testTag = "key-backspace", dark = true, onClick = { tap(onBackspace) }) { color ->
                                Icon(painterResource(R.drawable.ic_backspace), contentDescription = "Delete", tint = color)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One key: ivory (or ink for Delete), with a soft shadow; it springs down when pressed. */
@Composable
private fun Key(
    width: Dp,
    testTag: String,
    onClick: () -> Unit,
    dark: Boolean = false,
    content: @Composable (Color) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(10.dp)
    val background = if (dark) MaterialTheme.colorScheme.primary else CrosswordTheme.colors.card
    val contentColor = if (dark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .width(width)
            .height(KEY_HEIGHT)
            .pressScale(interaction, 0.88f)
            .softShadow(shape, 3.dp)
            .clip(shape)
            .background(background)
            .clickable(interaction, ripple(), role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) { content(contentColor) }
}
