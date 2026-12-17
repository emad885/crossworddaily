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
import androidx.compose.material3.Surface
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
private val KEY_HEIGHT = 52.dp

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

    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.navigationBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp)) {
            val keyWidth = (maxWidth - KEY_GAP * 9) / 10
            Column(verticalArrangement = Arrangement.spacedBy(KEY_GAP)) {
                ROWS.forEachIndexed { index, letters ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(KEY_GAP, Alignment.CenterHorizontally),
                    ) {
                        letters.forEach { letter ->
                            Key(width = keyWidth, testTag = "key-$letter", onClick = { tap { onLetter(letter) } }) {
                                Text(letter.toString(), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        if (index == ROWS.lastIndex) {
                            Key(width = keyWidth * 1.5f + KEY_GAP, testTag = "key-backspace", onClick = { tap(onBackspace) }) {
                                Icon(painterResource(R.drawable.ic_backspace), contentDescription = "Delete")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Key(width: Dp, testTag: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp,
        modifier = Modifier.width(width).height(KEY_HEIGHT).testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}
