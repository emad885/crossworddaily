package com.emd.crossworddaily.core.data

import com.emd.crossworddaily.core.data.content.BundledPuzzleImporter
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import com.emd.crossworddaily.core.puzzle.Cell
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.puzzle.PlayState
import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PuzzleRepositoryTest {
    private val db = inMemoryDatabase()
    private val source = FakeBundledPuzzleSource()
    private val versions = FakeContentVersionStore()
    private val importer = BundledPuzzleImporter(source, db.puzzleDao(), versions)
    private val repository = LocalPuzzleRepository(db.puzzleDao(), importer)
    private val progress = LocalProgressRepository(db.progressDao(), TestClock())

    @After
    fun close() = db.close()

    private fun bundle(id: String, date: String?, difficulty: String = "EASY") {
        source.files["$id.json"] = samplePuzzleJson(id, date, difficulty)
    }

    @Test
    fun `bundled puzzles are imported before the first query`() = runTest {
        bundle("a-hard", "2026-12-18", "HARD")
        bundle("a-easy", "2026-12-18", "EASY")
        bundle("b", "2026-12-19")

        val all = repository.observeAll().first()

        // Newest day first; easiest first within a day.
        assertThat(all.map { it.id }).containsExactly("b", "a-easy", "a-hard").inOrder()
        assertThat(versions.version).isEqualTo("v1")
    }

    @Test
    fun `import runs once per bundle version`() = runTest {
        bundle("a", "2026-12-18")
        repository.observeAll().first()
        repository.observeAll().first()
        assertThat(source.manifestReads).isEqualTo(1)

        // A new app version with new content imports again (new importer = new app launch).
        source.version = "v2"
        bundle("b", "2026-12-19")
        val relaunched = LocalPuzzleRepository(db.puzzleDao(), BundledPuzzleImporter(source, db.puzzleDao(), versions))

        assertThat(relaunched.observeAll().first().map { it.id }).containsExactly("b", "a")
    }

    @Test
    fun `a broken bundled puzzle is skipped, not fatal`() = runTest {
        bundle("good", "2026-12-18")
        source.files["broken.json"] = "{ not json"

        assertThat(repository.observeAll().first().map { it.id }).containsExactly("good")
    }

    @Test
    fun `re-importing a puzzle keeps the player's progress`() = runTest {
        bundle("a", "2026-12-18")
        val puzzle = repository.getPuzzle("a")!!
        progress.save(PlayState.start(puzzle).type('T'), elapsedMillis = 1_000)

        source.version = "v2"
        BundledPuzzleImporter(source, db.puzzleDao(), versions).importIfNeeded()

        assertThat(progress.load(puzzle)).isNotNull()
        assertThat(repository.observeAll().first().single().status).isEqualTo(PuzzleStatus.IN_PROGRESS)
    }

    @Test
    fun `latest daily falls back to the most recent earlier date, ordered by difficulty`() = runTest {
        bundle("d16-hard", "2026-12-16", "HARD")
        bundle("d16-easy", "2026-12-16", "EASY")
        bundle("d16-medium", "2026-12-16", "MEDIUM")
        bundle("d18-easy", "2026-12-18")

        val forThe17th = repository.observeLatestDaily(LocalDate.of(2026, 12, 17)).first()

        assertThat(forThe17th.map { it.difficulty })
            .containsExactly(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD).inOrder()
        assertThat(forThe17th.map { it.date }.distinct()).containsExactly(LocalDate.of(2026, 12, 16))
        assertThat(repository.observeLatestDaily(LocalDate.of(2026, 12, 1)).first()).isEmpty()
    }

    @Test
    fun `status follows progress`() = runTest {
        bundle("a", "2026-12-18")
        val puzzle = repository.getPuzzle("a")!!
        assertThat(repository.observeAll().first().single().status).isEqualTo(PuzzleStatus.NOT_STARTED)

        val solved = PlayState.start(puzzle).copy(
            entries = puzzle.grid.letterPositions.associateWith {
                (puzzle.grid[it] as Cell.Letter).solution
            },
        )
        progress.save(solved, elapsedMillis = 60_000)

        val summary = repository.observeAll().first().single()
        assertThat(summary.status).isEqualTo(PuzzleStatus.SOLVED)
        assertThat(summary.elapsedMillis).isEqualTo(60_000)
    }

    @Test
    fun `unknown puzzle id gives null`() = runTest {
        assertThat(repository.getPuzzle("missing")).isNull()
    }
}
