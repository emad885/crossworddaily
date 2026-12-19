package com.emd.crossworddaily.core.data

import com.emd.crossworddaily.core.data.testing.TestClock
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
    fun `future dailies are imported too, after the ones playable now`() = runTest {
        importer.today = { LocalDate.of(2026, 12, 18) }
        source.files["daily-2026-12-18-easy.json"] = samplePuzzleJson("daily-2026-12-18-easy", "2026-12-18", "EASY")
        source.files["daily-2027-06-01-hard.json"] = samplePuzzleJson("daily-2027-06-01-hard", "2027-06-01", "HARD")
        bundle("animals-easy-1", null)

        importer.importIfNeeded()

        assertThat(repository.getPuzzle("daily-2026-12-18-easy")).isNotNull()
        assertThat(repository.getPuzzle("animals-easy-1")).isNotNull()
        assertThat(repository.getPuzzle("daily-2027-06-01-hard")).isNotNull()
        assertThat(versions.version).isEqualTo("v1")
    }

    @Test
    fun `retired packs are removed, with their progress, when a new bundle arrives`() = runTest {
        source.files["geography-easy-1.json"] = samplePuzzleJson("geography-easy-1", null, "EASY")
            .replace("\"category\": null", "\"category\": \"geography\"")
        bundle("animals-easy-1", null)
        repository.observeAll().first()
        val old = repository.getPuzzle("geography-easy-1")!!
        progress.save(PlayState.start(old).type('T'), elapsedMillis = 1_000)

        source.version = "v2"
        source.files.remove("geography-easy-1.json")
        BundledPuzzleImporter(source, db.puzzleDao(), versions).importIfNeeded()

        assertThat(repository.getPuzzle("geography-easy-1")).isNull()
        assertThat(progress.load(old)).isNull()
        assertThat(repository.getPuzzle("animals-easy-1")).isNotNull()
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
    fun `the archive never shows future puzzles`() = runTest {
        bundle("past", "2026-12-16")
        bundle("today", "2026-12-17")
        bundle("future", "2026-12-18")
        bundle("category-only", null)

        val archive = repository.observeDailyArchive(LocalDate.of(2026, 12, 17)).first()

        assertThat(archive.map { it.id }).containsExactly("today", "past").inOrder()
    }

    @Test
    fun `categories are counted with solved totals`() = runTest {
        source.files["s1.json"] = samplePuzzleJson("s1", null).replace("\"category\": null", "\"category\": \"science\"")
        source.files["s2.json"] = samplePuzzleJson("s2", null).replace("\"category\": null", "\"category\": \"science\"")
        val puzzle = repository.getPuzzle("s1")!!
        progress.save(
            PlayState.start(puzzle).copy(entries = puzzle.grid.letterPositions.associateWith { (puzzle.grid[it] as Cell.Letter).solution }),
            elapsedMillis = 1,
        )

        val categories = repository.observeCategories().first()

        assertThat(categories).hasSize(1)
        assertThat(categories.single().category.title).isEqualTo("Science")
        assertThat(categories.single().total).isEqualTo(2)
        assertThat(categories.single().solved).isEqualTo(1)
        assertThat(repository.observeCategory("science").first().map { it.id }).containsExactly("s1", "s2")
        assertThat(repository.observeSolves().first().map { it.puzzleId }).containsExactly("s1")
    }

    @Test
    fun `unknown puzzle id gives null`() = runTest {
        assertThat(repository.getPuzzle("missing")).isNull()
    }
}
