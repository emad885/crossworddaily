package com.emd.crossworddaily.core.data

import com.emd.crossworddaily.core.data.testing.TestClock
import com.emd.crossworddaily.core.puzzle.Cell
import com.emd.crossworddaily.core.puzzle.Direction
import com.emd.crossworddaily.core.puzzle.PlayState
import com.emd.crossworddaily.core.puzzle.Position
import com.emd.crossworddaily.core.puzzle.TestPuzzles
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProgressRepositoryTest {
    private val db = inMemoryDatabase()
    private val clock = TestClock()
    private val repository = LocalProgressRepository(db.progressDao(), clock)
    private val puzzle = TestPuzzles.sample

    @After
    fun close() = db.close()

    private val solved = PlayState.start(puzzle).copy(
        entries = puzzle.grid.letterPositions.associateWith { (puzzle.grid[it] as Cell.Letter).solution },
    )

    @Test
    fun `a game round-trips through the database`() = runTest {
        val state = PlayState.start(puzzle).type('T').type('R').select(Position(1, 1)).revealSquare().select(Position(2, 2))

        repository.save(state, elapsedMillis = 42_000, hintsUsed = 2)
        val saved = repository.load(puzzle)!!

        assertThat(saved.entries).isEqualTo(state.entries)
        assertThat(saved.entries[Position(1, 1)]).isEqualTo('O')
        assertThat(saved.cursor).isEqualTo(Position(2, 2))
        assertThat(saved.direction).isEqualTo(Direction.ACROSS)
        assertThat(saved.elapsedMillis).isEqualTo(42_000)
        assertThat(saved.hintsUsed).isEqualTo(2)
        assertThat(saved.revealed).containsExactly(Position(1, 1))
        assertThat(saved.completedAt).isNull()
        assertThat(saved.toPlayState(puzzle)).isEqualTo(state)
    }

    @Test
    fun `never-started puzzles have no save`() = runTest {
        assertThat(repository.load(puzzle)).isNull()
    }

    @Test
    fun `completion time is recorded once and never moves`() = runTest {
        clock.now = Instant.parse("2026-12-18T09:05:00Z")
        repository.save(solved, elapsedMillis = 300_000)

        clock.now = Instant.parse("2026-12-19T10:00:00Z")
        repository.save(solved.backspace(), elapsedMillis = 310_000) // played on after solving

        assertThat(repository.load(puzzle)!!.completedAt).isEqualTo(Instant.parse("2026-12-18T09:05:00Z"))
    }

    @Test
    fun `a save that no longer fits the puzzle is ignored`() = runTest {
        repository.save(PlayState.start(puzzle).type('T'), elapsedMillis = 1)
        // Same id, different grid: the puzzle file was replaced since the game was saved.
        val changed = TestPuzzles.fromRows("CAB", "ORE", "WET").copy(id = puzzle.id)

        assertThat(repository.load(changed)).isNull()
    }

    @Test
    fun `reset forgets progress`() = runTest {
        repository.save(PlayState.start(puzzle).type('T'), elapsedMillis = 1)
        repository.reset(puzzle.id)
        assertThat(repository.load(puzzle)).isNull()
    }
}
