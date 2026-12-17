package com.emd.crossworddaily.feature.puzzle

import com.emd.crossworddaily.core.data.testing.FakeHintRepository
import com.emd.crossworddaily.core.data.testing.FakeProgressRepository
import com.emd.crossworddaily.core.data.testing.FakePuzzleRepository
import com.emd.crossworddaily.core.data.testing.FakeSettingsRepository
import com.emd.crossworddaily.core.data.testing.MainDispatcherRule
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.emd.crossworddaily.core.puzzle.PlayState
import com.emd.crossworddaily.core.puzzle.TestPuzzles
import com.emd.crossworddaily.core.ui.theme.CrosswordDailyTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Drives the real screen composables, wired to a PlayState held in the test,
 * so taps go through exactly the code a player's taps do.
 */
@RunWith(RobolectricTestRunner::class)
class PuzzleScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun showScreen() {
        compose.setContent {
            var game by remember { mutableStateOf(PlayState.start(TestPuzzles.sample)) }
            CrosswordDailyTheme {
                PuzzleScreen(
                    state = PuzzleUiState.Playing("Sample Mini", TestPuzzles.sample.difficulty, game),
                    actions = PuzzleActions(
                        onCellTapped = { game = game.select(it) },
                        onLetter = { game = game.type(it) },
                        onBackspace = { game = game.backspace() },
                        onToggleDirection = { game = game.toggleDirection() },
                        onNextClue = { game = game.nextClue() },
                        onPreviousClue = { game = game.previousClue() },
                        onClueSelected = { game = game.selectClue(it) },
                        onCheckWord = { game = game.checkWord() },
                        onRevealSquare = { game = game.revealSquare() },
                    ),
                )
            }
        }
    }

    private fun cell(row: Int, col: Int) = compose.onNodeWithTag("cell-$row-$col")

    @Test
    fun `starts with the cursor on the first square and its clue shown`() {
        cell(0, 0).assertIsSelected()
        cell(0, 0).assertContentDescriptionContains("1 Across, 1 Down. Row 1, column 1. Empty")
        compose.onNodeWithTag("clue-bar").assertTextContains("Make an attempt")
    }

    @Test
    fun `typing on the keyboard fills squares in order`() {
        compose.onNodeWithTag("key-T").performClick()
        compose.onNodeWithTag("key-R").performClick()

        cell(0, 0).assertContentDescriptionContains("T", substring = true)
        cell(0, 1).assertContentDescriptionContains("R", substring = true)
        cell(0, 2).assertIsSelected()
    }

    @Test
    fun `delete key clears the previous square`() {
        compose.onNodeWithTag("key-T").performClick()
        compose.onNodeWithTag("key-backspace").performClick()

        cell(0, 0).assertContentDescriptionContains("Empty", substring = true)
        cell(0, 0).assertIsSelected()
    }

    @Test
    fun `tapping a square selects it, tapping again switches direction`() {
        cell(1, 3).performClick()
        cell(1, 3).assertIsSelected()
        compose.onNodeWithTag("clue-bar").assertTextContains("Horse's foot")

        cell(1, 3).performClick()
        compose.onNodeWithTag("clue-bar").assertTextContains("Repair")
    }

    @Test
    fun `tapping the clue bar switches direction`() {
        compose.onNodeWithTag("clue-bar").performClick()

        compose.onNodeWithTag("clue-bar").assertTextContains("\"Your\", in old poetry")
    }

    @Test
    fun `the clue list jumps to a clue`() {
        compose.onNodeWithContentDescription("All clues").performClick()
        compose.onNodeWithTag("clue-list").performScrollToNode(hasText("Repair"))
        compose.onNodeWithText("Repair").performClick()

        compose.onNodeWithTag("clue-bar").assertTextContains("Repair")
        cell(1, 3).assertIsSelected()
    }

    @Test
    fun `hints from the hint sheet mark and reveal squares`() {
        compose.onNodeWithTag("key-X").performClick() // wrong letter in the T square
        cell(0, 0).performClick() // back to it

        compose.onNodeWithContentDescription("Hints").performClick()
        compose.onNodeWithTag("hint-Check word").performScrollTo().performClick()
        cell(0, 0).assertContentDescriptionContains("Marked wrong", substring = true)

        compose.onNodeWithContentDescription("Hints").performClick()
        compose.onNodeWithTag("hint-Reveal square").performScrollTo().performClick()
        cell(0, 0).assertContentDescriptionContains("T. Revealed", substring = true)
    }
}
