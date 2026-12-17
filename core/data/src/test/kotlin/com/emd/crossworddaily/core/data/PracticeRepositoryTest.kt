package com.emd.crossworddaily.core.data

import androidx.test.core.app.ApplicationProvider
import com.emd.crossworddaily.core.data.content.BundledPuzzleImporter
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import com.emd.crossworddaily.core.data.testing.TestClock
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.puzzle.PlayState
import com.google.common.truth.Truth.assertThat
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PracticeRepositoryTest {
    private val db = inMemoryDatabase()
    private val clock = TestClock()
    private val practice = LocalPracticeRepository(ApplicationProvider.getApplicationContext(), db.puzzleDao(), clock)
    private val puzzles = LocalPuzzleRepository(
        db.puzzleDao(),
        BundledPuzzleImporter(FakeBundledPuzzleSource(), db.puzzleDao(), FakeContentVersionStore()),
    )
    private val progress = LocalProgressRepository(db.progressDao(), clock)

    @After
    fun close() = db.close()

    private suspend fun solve(id: String) {
        val puzzle = puzzles.getPuzzle(id)!!
        var state = PlayState.start(puzzle)
        puzzle.clues.forEach { clue -> state = state.selectClue(clue).revealWord() }
        progress.save(state, elapsedMillis = 60_000, hintsUsed = 0)
    }

    @Test
    fun `builds playable puzzles from the bundled clues`() = runTest {
        for (difficulty in listOf(Difficulty.EASY, Difficulty.MEDIUM)) {
            val id = practice.newPuzzle(difficulty)!!
            val puzzle = puzzles.getPuzzle(id)!!
            assertThat(puzzle.difficulty).isEqualTo(difficulty)
            assertThat(puzzle.clues.all { it.text.isNotBlank() }).isTrue()
        }
        val state = practice.observe().first()
        assertThat(state.unfinished.keys).containsExactly(Difficulty.EASY, Difficulty.MEDIUM)
    }

    @Test
    fun `new puzzle replaces an unfinished one but keeps solved ones`() = runTest {
        val solved = practice.newPuzzle(Difficulty.EASY)!!
        solve(solved)
        clock.now = clock.now.plus(Duration.ofMinutes(1))
        val abandoned = practice.newPuzzle(Difficulty.EASY)!!
        clock.now = clock.now.plus(Duration.ofMinutes(1))
        val latest = practice.newPuzzle(Difficulty.EASY)!!

        assertThat(puzzles.getPuzzle(abandoned)).isNull()
        assertThat(puzzles.getPuzzle(solved)).isNotNull()
        val state = practice.observe().first()
        assertThat(state.unfinished.getValue(Difficulty.EASY).id).isEqualTo(latest)
        assertThat(state.unfinished.getValue(Difficulty.EASY).status).isEqualTo(PuzzleStatus.NOT_STARTED)
        assertThat(state.solved).isEqualTo(1)
    }

    @Test
    fun `practice is kept out of lists and statistics`() = runTest {
        solve(practice.newPuzzle(Difficulty.EASY)!!)
        assertThat(puzzles.observeSolves().first()).isEmpty()
        assertThat(puzzles.observeAll().first()).isEmpty()
    }
}
