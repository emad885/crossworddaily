package com.emd.crossworddaily.feature.puzzle

import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.data.model.PuzzleSummary
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import java.time.LocalDate
import com.emd.crossworddaily.core.data.testing.FakePracticeRepository
import com.emd.crossworddaily.core.data.testing.FakeHintRepository
import com.emd.crossworddaily.core.data.testing.FakeProgressRepository
import com.emd.crossworddaily.core.data.testing.FakePuzzleRepository
import com.emd.crossworddaily.core.data.testing.FakeSettingsRepository
import com.emd.crossworddaily.core.data.testing.MainDispatcherRule
import androidx.lifecycle.SavedStateHandle
import com.emd.crossworddaily.core.data.model.SavedGame
import com.emd.crossworddaily.core.data.settings.Settings
import com.emd.crossworddaily.core.puzzle.Cell
import com.emd.crossworddaily.core.puzzle.Direction
import com.emd.crossworddaily.core.puzzle.Position
import com.emd.crossworddaily.core.puzzle.TestPuzzles
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PuzzleViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val puzzle = TestPuzzles.sample // TRY# / HOOF / YOGI / #MAX
    private val settings = FakeSettingsRepository()
    private val progress = FakeProgressRepository()
    private val hints = FakeHintRepository(tokens = 3)
    private val solutions = puzzle.grid.letterPositions.associateWith { (puzzle.grid[it] as Cell.Letter).solution }

    private val practice = FakePracticeRepository(nextId = "practice-next")

    private fun TestScope.viewModel(
        id: String = puzzle.id,
        repository: FakePuzzleRepository = FakePuzzleRepository(puzzle, puzzle.copy(id = "practice-1")),
    ) = PuzzleViewModel(
        SavedStateHandle(mapOf("puzzleId" to id)),
        repository,
        progress,
        practice,
        settings,
        hints,
        testScheduler.timeSource, // virtual time: delays and the timer move together
    )

    private fun test(body: suspend TestScope.() -> Unit) = runTest(mainDispatcher.dispatcher) { body() }

    private val PuzzleViewModel.playing get() = uiState.value as PuzzleUiState.Playing
    private val PuzzleViewModel.game get() = playing.game

    /** Type everything except the last square of 7 Across (MAX), leaving the cursor there. */
    private fun PuzzleViewModel.fillAllButLast() {
        solutions.filterKeys { it != Position(3, 3) }.forEach { (position, letter) ->
            onCellTapped(position)
            if (game.direction != Direction.ACROSS) onToggleDirection()
            onLetter(letter)
        }
        onCellTapped(Position(3, 3))
    }

    // --- Loading ------------------------------------------------------------------------

    @Test
    fun `loads a new puzzle with the cursor on 1 Across`() = test {
        val state = viewModel().playing

        assertThat(state.title).isEqualTo("Sample Mini")
        assertThat(state.game.currentClue.label).isEqualTo("1 Across")
        assertThat(state.solved).isFalse()
    }

    @Test
    fun `an unknown puzzle shows not found`() = test {
        assertThat(viewModel("nope").uiState.value).isEqualTo(PuzzleUiState.NotFound)
    }

    @Test
    fun `restores a saved game, timer and all`() = test {
        progress.saves[puzzle.id] = SavedGame(
            puzzleId = puzzle.id,
            entries = mapOf(Position(1, 0) to 'H'),
            revealed = emptySet(),
            cursor = Position(1, 1),
            direction = Direction.ACROSS,
            elapsedMillis = 65_000,
            hintsUsed = 1,
            completedAt = null,
        )

        val vm = viewModel()

        assertThat(vm.game.entries).containsExactly(Position(1, 0), 'H')
        assertThat(vm.game.cursor).isEqualTo(Position(1, 1))
        assertThat(vm.playing.hintsUsed).isEqualTo(1)
        assertThat(vm.elapsedMillis.value).isEqualTo(65_000)
    }

    // --- Playing ------------------------------------------------------------------------

    @Test
    fun `typing fills squares and advances, delete goes back`() = test {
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
    fun `the skip-filled-squares setting is applied`() = test {
        settings.state.value = Settings(skipFilledSquares = true)
        val vm = viewModel()
        vm.onCellTapped(Position(0, 1))
        vm.onLetter('R')
        vm.onCellTapped(Position(0, 0))

        vm.onLetter('T')

        assertThat(vm.game.cursor).isEqualTo(Position(0, 2)) // jumped over the R
    }

    @Test
    fun `tapping and clue navigation move the selection`() = test {
        val vm = viewModel()
        vm.onCellTapped(Position(2, 2))
        assertThat(vm.game.currentClue.label).isEqualTo("6 Across")

        vm.onToggleDirection()
        assertThat(vm.game.currentClue.label).isEqualTo("3 Down")

        vm.onNextClue()
        assertThat(vm.game.currentClue.label).isEqualTo("5 Down")
        vm.onClueSelected(puzzle.acrossClues.first())
        assertThat(vm.game.currentClue.label).isEqualTo("1 Across")
    }

    // --- Saving -------------------------------------------------------------------------

    @Test
    fun `typing is saved shortly afterwards, in one write`() = test {
        val vm = viewModel()
        vm.onLetter('T')
        vm.onLetter('R')
        assertThat(progress.saveCount).isEqualTo(0)

        advanceTimeBy(600)

        assertThat(progress.saveCount).isEqualTo(1)
        assertThat(progress.saves.getValue(puzzle.id).entries).hasSize(2)
    }

    @Test
    fun `just opening a puzzle doesn't save it`() = test {
        val vm = viewModel()
        vm.onScreenResumed()
        vm.onCellTapped(Position(2, 2))
        vm.onScreenPaused()
        runCurrent()

        assertThat(progress.saves).isEmpty()
    }

    @Test
    fun `leaving the screen saves immediately`() = test {
        val vm = viewModel()
        vm.onScreenResumed()
        vm.onLetter('T')
        vm.onScreenPaused()
        runCurrent()

        assertThat(progress.saves.getValue(puzzle.id).entries).containsExactly(Position(0, 0), 'T')
    }

    // --- Timer --------------------------------------------------------------------------

    @Test
    fun `the timer runs only while the screen is showing`() = test {
        val vm = viewModel()
        vm.onScreenResumed()
        advanceTimeBy(5_000)
        vm.onScreenPaused()
        advanceTimeBy(60_000) // app in background
        vm.onScreenResumed()
        advanceTimeBy(3_000)
        vm.onScreenPaused()

        assertThat(vm.elapsedMillis.value).isEqualTo(8_000)
    }

    // --- Completion ---------------------------------------------------------------------

    @Test
    fun `solving stops the timer, shows completion and saves at once`() = test {
        val vm = viewModel()
        vm.onScreenResumed()
        vm.fillAllButLast()
        advanceTimeBy(42_000)

        vm.onLetter('X')
        runCurrent()
        advanceTimeBy(10_000)

        assertThat(vm.playing.solved).isTrue()
        assertThat(vm.playing.showCompletion).isTrue()
        assertThat(vm.playing.solvedThisSession).isTrue()
        assertThat(vm.elapsedMillis.value).isEqualTo(42_000)
        assertThat(progress.saves.getValue(puzzle.id).completedAt).isNotNull()
        vm.onScreenPaused()
    }

    @Test
    fun `a solved puzzle can't be edited`() = test {
        progress.saves[puzzle.id] = SavedGame(puzzle.id, solutions, emptySet(), Position(0, 0), Direction.ACROSS, 1_000, 0, Instant.EPOCH)
        val vm = viewModel()

        vm.onBackspace()
        vm.onLetter('Q')

        assertThat(vm.playing.solved).isTrue()
        assertThat(vm.playing.showCompletion).isFalse() // results are one tap away, not forced
        assertThat(vm.playing.solvedThisSession).isFalse() // so no interstitial on leaving
        assertThat(vm.game.entries).isEqualTo(solutions)
    }

    @Test
    fun `a full grid with mistakes shows the not-quite notice once`() = test {
        val vm = viewModel()
        vm.fillAllButLast()

        vm.onLetter('Q') // wrong last letter
        assertThat(vm.playing.message).isEqualTo(PuzzleMessage.NOT_QUITE)
        assertThat(vm.playing.solved).isFalse()

        vm.onMessageShown()
        assertThat(vm.playing.message).isNull()
    }

    // --- Hints --------------------------------------------------------------------------

    @Test
    fun `checking is free and marks wrong squares`() = test {
        val vm = viewModel()
        vm.onLetter('X') // wrong: should be T

        vm.onCheckWord()

        assertThat(vm.game.markedWrong).containsExactly(Position(0, 0))
        assertThat(vm.playing.hintsUsed).isEqualTo(1)
        assertThat(hints.state.value.tokens).isEqualTo(3)
    }

    @Test
    fun `checking with no mistakes says so`() = test {
        val vm = viewModel()
        vm.onLetter('T')
        vm.onCheckPuzzle()

        assertThat(vm.playing.message).isEqualTo(PuzzleMessage.ALL_CORRECT_SO_FAR)
    }

    @Test
    fun `revealing a word spends tokens, fills it and explains it`() = test {
        val vm = viewModel()

        vm.onRevealWord()

        assertThat(hints.state.value.tokens).isEqualTo(1)
        assertThat(vm.game.revealed).containsExactly(Position(0, 0), Position(0, 1), Position(0, 2))
        assertThat(vm.playing.explanation?.answer).isEqualTo("TRY")
        assertThat(vm.playing.hintsUsed).isEqualTo(1)
    }

    @Test
    fun `revealing without enough tokens does nothing but explain why`() = test {
        hints.state.value = hints.state.value.copy(tokens = 1)
        val vm = viewModel()

        vm.onRevealWord()

        assertThat(vm.game.revealed).isEmpty()
        assertThat(vm.playing.message).isEqualTo(PuzzleMessage.OUT_OF_HINTS)
        assertThat(hints.state.value.tokens).isEqualTo(1)
    }

    @Test
    fun `revealing what's already correct costs nothing`() = test {
        val vm = viewModel()
        vm.onLetter('T')
        vm.onCellTapped(Position(0, 0))

        vm.onRevealSquare()

        assertThat(vm.playing.message).isEqualTo(PuzzleMessage.ALREADY_CORRECT)
        assertThat(hints.state.value.tokens).isEqualTo(3)
    }

    @Test
    fun `revealed squares are saved`() = test {
        val vm = viewModel()
        vm.onRevealSquare()
        advanceTimeBy(600)

        assertThat(progress.saves.getValue(puzzle.id).revealed).containsExactly(Position(0, 0))
        assertThat(progress.saves.getValue(puzzle.id).hintsUsed).isEqualTo(1)
    }

    @Test
    fun `watching a rewarded ad adds hints`() = test {
        val vm = viewModel()
        vm.onRewardEarned()

        assertThat(hints.state.value.tokens).isEqualTo(5)
        assertThat(vm.playing.message).isEqualTo(PuzzleMessage.HINTS_EARNED)
    }

    @Test
    fun `a practice puzzle offers the next one at the same difficulty`() = test {
        assertThat(viewModel().playing.isPractice).isFalse()

        val vm = viewModel("practice-1")
        assertThat(vm.playing.isPractice).isTrue()
        var opened: String? = null
        vm.onNextPractice { opened = it }
        assertThat(practice.requested).containsExactly(puzzle.difficulty)
        assertThat(opened).isEqualTo("practice-next")
        assertThat(vm.playing.buildingNext).isFalse()
    }

    @Test
    fun `a daily offers the easiest unsolved puzzle from the same day`() = test {
        val day = LocalDate.of(2026, 12, 18)
        val daily = puzzle.copy(id = "d-easy", date = day, difficulty = Difficulty.EASY)
        val repository = FakePuzzleRepository(daily)
        fun summary(id: String, difficulty: Difficulty, status: PuzzleStatus, date: LocalDate = day) =
            PuzzleSummary(id, "title", date, difficulty, null, status, 0)
        repository.summaries.value = listOf(
            summary("d-easy", Difficulty.EASY, PuzzleStatus.IN_PROGRESS),
            summary("d-hard", Difficulty.HARD, PuzzleStatus.NOT_STARTED),
            summary("d-medium", Difficulty.MEDIUM, PuzzleStatus.SOLVED),
        )

        assertThat(viewModel("d-easy", repository).playing.next).isEqualTo(NextPuzzle("d-hard", "Hard"))

        repository.summaries.value = listOf(summary("d-easy", Difficulty.EASY, PuzzleStatus.IN_PROGRESS))
        assertThat(viewModel("d-easy", repository).playing.next).isNull()
    }
}
