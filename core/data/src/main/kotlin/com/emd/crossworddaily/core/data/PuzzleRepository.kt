package com.emd.crossworddaily.core.data

import com.emd.crossworddaily.core.data.content.BundledPuzzleImporter
import com.emd.crossworddaily.core.data.db.PuzzleDao
import com.emd.crossworddaily.core.data.db.PuzzleSummaryRow
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import com.emd.crossworddaily.core.data.model.PuzzleSummary
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.puzzle.Puzzle
import com.emd.crossworddaily.core.puzzle.PuzzleParser
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Where screens get puzzles from. Screens never touch the database directly. */
interface PuzzleRepository {
    /** Every puzzle on the device, newest first and easiest first within a day, with the player's status. */
    fun observeAll(): Flow<List<PuzzleSummary>>

    /**
     * The daily puzzles for [date], or if there are none yet, for the most recent earlier
     * date that has some. Ordered easy, medium, hard.
     */
    fun observeLatestDaily(date: LocalDate): Flow<List<PuzzleSummary>>

    suspend fun getPuzzle(id: String): Puzzle?
}

@OptIn(ExperimentalCoroutinesApi::class)
class LocalPuzzleRepository @Inject constructor(
    private val dao: PuzzleDao,
    private val importer: BundledPuzzleImporter,
) : PuzzleRepository {

    override fun observeAll(): Flow<List<PuzzleSummary>> = afterImport {
        dao.observeSummaries().map { rows ->
            rows.map { it.toSummary() }
                .sortedWith(compareByDescending<PuzzleSummary> { it.date }.thenBy { it.difficulty })
        }
    }

    override fun observeLatestDaily(date: LocalDate): Flow<List<PuzzleSummary>> = afterImport {
        dao.observeLatestDateOnOrBefore(date.toString()).flatMapLatest { latest ->
            if (latest == null) {
                flowOf(emptyList())
            } else {
                dao.observeSummariesForDate(latest).map { rows ->
                    rows.map { it.toSummary() }.sortedBy { it.difficulty }
                }
            }
        }
    }

    override suspend fun getPuzzle(id: String): Puzzle? {
        importer.importIfNeeded()
        return dao.get(id)?.let { PuzzleParser.parse(it.json) }
    }

    /** Makes sure bundled puzzles are in the database before the first query runs. */
    private fun <T> afterImport(query: () -> Flow<T>): Flow<T> = flow {
        importer.importIfNeeded()
        emitAll(query())
    }
}

internal fun PuzzleSummaryRow.toSummary() = PuzzleSummary(
    id = id,
    title = title,
    date = date?.let(LocalDate::parse),
    difficulty = Difficulty.valueOf(difficulty),
    category = category,
    status = when {
        completedAt != null -> PuzzleStatus.SOLVED
        started -> PuzzleStatus.IN_PROGRESS
        else -> PuzzleStatus.NOT_STARTED
    },
    elapsedMillis = elapsedMillis ?: 0,
)
