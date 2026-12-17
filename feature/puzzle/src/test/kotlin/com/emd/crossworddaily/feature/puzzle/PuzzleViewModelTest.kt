package com.emd.crossworddaily.feature.puzzle

import androidx.lifecycle.SavedStateHandle
import com.emd.crossworddaily.core.data.settings.Settings
import com.emd.crossworddaily.core.puzzle.Direction
import com.emd.crossworddaily.core.puzzle.Position
import com.emd.crossworddaily.core.puzzle.TestPuzzles
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test

class PuzzleViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val puzzle = TestPuzzles.sample // TRY# / HOOF / YOGI / #MAX
    private val settings = FakeSettingsRepository()

    private fun viewModel(id: String = puzzle.id) = PuzzleViewModel(
        SavedStateHandle(mapOf("puzzleId" to id)),
        FakePuzzleRepository(puzzle),
        settings,
    )

    private val PuzzleViewModel.game get() = (uiState.value as PuzzleUiState.Playing).game

    @Test
    fun `loads the puzzle with the cursor on 1 Across`() {
        val state = viewModel().uiState.value as PuzzleUiState.Playing

        assertThat(state.title).isEqualTo("Sample Mini")
        assertThat(state.game.currentClue.label).isEqualTo("1 Across")
    }

    @Test
    fun `an unknown puzzle shows not found`() {
        assertThat(viewModel("nope").uiState.value).isEqualTo(PuzzleUiState.NotFound)
    }

    @Test
    fun `typing fills squares and advances`() {
        val vm = viewModel()
        vm.onLetter('t')
        vm.onLetter('r')

        assertThat(vm.game.entries).containsExactly(Position(0, 0), 'T', Position(0, 1), 'R')
        assertThat(vm.game.cursor).isEqualTo(Position(0, 2))

        vm.onBackspace()
        assertThat(vm.game.cursor).isEqualTo(Position(0, 1))
        assertThat(vm.game.entries).containsExactly(Position(0, 0), 'T')
    }

    @Test
    fun `the skip-filled-squares setting is applied`() {
        settings.state.value = Settings(skipFilledSquares = true)
        val vm = viewModel()
        vm.onCellTapped(Position(0, 1))
        vm.onLetter('R')
        vm.onCellTapped(Position(0, 0))

        vm.onLetter('T')

        assertThat(vm.game.cursor).isEqualTo(Position(0, 2)) // jumped over the R
    }

    @Test
    fun `tapping and clue navigation move the selection`() {
        val vm = viewModel()
        vm.onCellTapped(Position(2, 2))
        assertThat(vm.game.currentClue.label).isEqualTo("6 Across")

        vm.onToggleDirection()
        assertThat(vm.game.direction).isEqualTo(Direction.DOWN)
        assertThat(vm.game.currentClue.label).isEqualTo("3 Down")

        vm.onNextClue()
        assertThat(vm.game.currentClue.label).isEqualTo("5 Down")
        vm.onPreviousClue()
        assertThat(vm.game.currentClue.label).isEqualTo("3 Down")
    }
}
