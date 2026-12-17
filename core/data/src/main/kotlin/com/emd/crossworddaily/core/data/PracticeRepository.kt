package com.emd.crossworddaily.core.data

import android.content.Context
import android.util.Log
import com.emd.crossworddaily.core.data.db.PuzzleDao
import com.emd.crossworddaily.core.data.db.PuzzleEntity
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import com.emd.crossworddaily.core.data.model.PuzzleSummary
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.puzzle.fill.BankClue
import com.emd.crossworddaily.core.puzzle.fill.PracticeBuilder
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Every practice puzzle's id starts with this. */
const val PRACTICE_ID_PREFIX = "practice-"

/** Practice at a glance: the puzzle to continue at each difficulty, and how many are solved. */
data class PracticeState(
    val unfinished: Map<Difficulty, PuzzleSummary> = emptyMap(),
    val solved: Int = 0,
)

/**
 * Endless practice: brand-new puzzles built on the phone from the clue bank (see
 * [PracticeBuilder]). They're stored like any other puzzle, so the puzzle screen, saving and
 * hints work unchanged, but they're marked source = "practice" and kept out of the daily
 * lists, streaks and statistics.
 */
interface PracticeRepository {
    fun observe(): Flow<PracticeState>

    /**
     * Builds and saves a new puzzle, replacing any unfinished one at [difficulty], and
     * returns its id; null if no grid could be built.
     */
    suspend fun newPuzzle(difficulty: Difficulty): String?

    /** Loads the clue bank in the background, so the first Play is instant. */
    suspend fun warmUp()
}

@Singleton
class LocalPracticeRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: PuzzleDao,
    private val clock: Clock,
) : PracticeRepository {
    private val mutex = Mutex()
    private var builder: PracticeBuilder? = null

    override fun observe(): Flow<PracticeState> = dao.observePractice().map { rows ->
        val summaries = rows.map { it.toSummary() }
        PracticeState(
            // Rows are newest first, so the first unfinished one per difficulty wins.
            unfinished = summaries.filter { it.status != PuzzleStatus.SOLVED }
                .groupBy { it.difficulty }
                .mapValues { it.value.first() },
            solved = summaries.count { it.status == PuzzleStatus.SOLVED },
        )
    }

    override suspend fun warmUp() {
        withContext(Dispatchers.Default) { builder() }
    }

    override suspend fun newPuzzle(difficulty: Difficulty): String? = withContext(Dispatchers.Default) {
        val builder = builder() ?: return@withContext null
        val now = clock.millis()
        // Zero-padded so ids sort by time (newest first in observePractice).
        val id = "$PRACTICE_ID_PREFIX%015d-%s".format(now, difficulty.name.lowercase())
        val label = difficulty.name.lowercase().replaceFirstChar { it.uppercase() }
        val file = builder.build(difficulty, Random(now), id = id, title = "Practice · $label") ?: return@withContext null
        dao.deleteUnfinishedPractice(difficulty.name)
        dao.upsert(
            listOf(
                PuzzleEntity(
                    id = id,
                    title = file.title,
                    date = null,
                    difficulty = difficulty.name,
                    category = null,
                    json = PracticeBuilder.json.encodeToString(file),
                    source = SOURCE,
                ),
            ),
        )
        id
    }

    /** Loads the bundled clues once (about 1,500 lines; a fraction of a second). */
    private suspend fun builder(): PracticeBuilder? = mutex.withLock {
        builder ?: try {
            val json = Json { ignoreUnknownKeys = true }
            val clues = context.assets.open(CLUES).bufferedReader().useLines { lines ->
                lines.filter { it.isNotBlank() }.map { json.decodeFromString<BankClue>(it) }.toList()
            }
            PracticeBuilder(clues).also { builder = it }
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't load practice clues", e)
            null
        }
    }

    private companion object {
        const val TAG = "PracticeRepository"
        const val CLUES = "practice/clues.jsonl"
        const val SOURCE = "practice"
    }
}
