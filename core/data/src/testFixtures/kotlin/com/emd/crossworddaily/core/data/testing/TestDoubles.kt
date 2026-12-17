package com.emd.crossworddaily.core.data.testing

// In-memory stand-ins for the repositories, shared by every module's tests.

import com.emd.crossworddaily.core.data.HintBalance
import com.emd.crossworddaily.core.data.HintRepository
import com.emd.crossworddaily.core.data.PracticeRepository
import com.emd.crossworddaily.core.data.PracticeState
import com.emd.crossworddaily.core.data.PremiumRepository
import com.emd.crossworddaily.core.data.ProgressRepository
import com.emd.crossworddaily.core.data.PuzzleRepository
import com.emd.crossworddaily.core.data.model.CategorySummary
import com.emd.crossworddaily.core.data.model.SavedGame
import com.emd.crossworddaily.core.data.model.Solve
import com.emd.crossworddaily.core.data.model.PuzzleSummary
import com.emd.crossworddaily.core.data.settings.Settings
import com.emd.crossworddaily.core.data.settings.SettingsRepository
import com.emd.crossworddaily.core.data.settings.ThemeMode
import com.emd.crossworddaily.core.puzzle.PlayState
import com.emd.crossworddaily.core.puzzle.Puzzle
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import com.emd.crossworddaily.core.puzzle.Difficulty
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

class FakePuzzleRepository(private vararg val puzzles: Puzzle) : PuzzleRepository {
    val summaries = MutableStateFlow<List<PuzzleSummary>>(emptyList())
    val categories = MutableStateFlow<List<CategorySummary>>(emptyList())
    val solves = MutableStateFlow<List<Solve>>(emptyList())

    override fun observeAll(): Flow<List<PuzzleSummary>> = summaries
    override fun observeLatestDaily(date: LocalDate): Flow<List<PuzzleSummary>> = summaries.map { list ->
        val latest = list.mapNotNull { it.date }.filter { it <= date }.maxOrNull()
        list.filter { it.date == latest && latest != null }
    }
    override fun observeDailyArchive(today: LocalDate): Flow<List<PuzzleSummary>> =
        summaries.map { list -> list.filter { it.date != null && it.date!! <= today }.sortedByDescending { it.date } }
    override fun observeCategories(): Flow<List<CategorySummary>> = categories
    override fun observeCategory(categoryId: String): Flow<List<PuzzleSummary>> =
        summaries.map { list -> list.filter { it.category == categoryId } }
    override fun observeSolves(): Flow<List<Solve>> = solves
    override suspend fun getPuzzle(id: String): Puzzle? = puzzles.firstOrNull { it.id == id }
}

/** Practice with a scripted state; [newPuzzle] returns [nextId] and records the request. */
class FakePracticeRepository(var nextId: String? = "practice-1") : PracticeRepository {
    val state = MutableStateFlow(PracticeState())
    val requested = mutableListOf<Difficulty>()
    override fun observe(): Flow<PracticeState> = state
    override suspend fun newPuzzle(difficulty: Difficulty): String? {
        requested += difficulty
        return nextId
    }
    override suspend fun warmUp() = Unit
}

class FakePremiumRepository(premium: Boolean = false) : PremiumRepository {
    val state = MutableStateFlow(premium)
    override val isPremium: Flow<Boolean> = state
    override suspend fun setPremium(premium: Boolean) { state.value = premium }
}

/** Keeps saves in memory, applying the same start/completion rules as the real repository. */
class FakeProgressRepository : ProgressRepository {
    val saves = mutableMapOf<String, SavedGame>()
    var saveCount = 0

    override suspend fun load(puzzle: Puzzle): SavedGame? = saves[puzzle.id]

    override suspend fun save(state: PlayState, elapsedMillis: Long, hintsUsed: Int) {
        saveCount++
        val previous = saves[state.puzzle.id]
        saves[state.puzzle.id] = SavedGame(
            puzzleId = state.puzzle.id,
            entries = state.entries,
            revealed = state.revealed,
            cursor = state.cursor,
            direction = state.direction,
            elapsedMillis = elapsedMillis,
            hintsUsed = hintsUsed,
            completedAt = previous?.completedAt ?: Instant.EPOCH.takeIf { state.isSolved },
        )
    }

    override suspend fun reset(puzzleId: String) {
        saves.remove(puzzleId)
    }
}

class FakeHintRepository(tokens: Int = 3, unlimited: Boolean = false) : HintRepository {
    val state = MutableStateFlow(HintBalance(tokens, unlimited))
    override val balance: Flow<HintBalance> = state
    override suspend fun spend(cost: Int): Boolean {
        val current = state.value
        if (!current.canAfford(cost)) return false
        if (!current.unlimited) state.value = current.copy(tokens = current.tokens - cost)
        return true
    }
    override suspend fun grant(tokens: Int) = state.update { it.copy(tokens = it.tokens + tokens) }
}

class FakeSettingsRepository(initial: Settings = Settings()) : SettingsRepository {
    val state = MutableStateFlow(initial)
    override val settings: Flow<Settings> = state
    override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }
    override suspend fun setSkipFilledSquares(enabled: Boolean) = state.update { it.copy(skipFilledSquares = enabled) }
    override suspend fun setShowTimer(enabled: Boolean) = state.update { it.copy(showTimer = enabled) }
    override suspend fun setOnboardingComplete(complete: Boolean) = state.update { it.copy(onboardingComplete = complete) }
    override suspend fun setDailyReminder(enabled: Boolean) = state.update { it.copy(dailyReminder = enabled) }
}

/** A clock the test controls. UTC, so dates don't depend on the machine's time zone. */
class TestClock(var now: Instant = Instant.parse("2026-12-18T09:00:00Z")) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId): Clock = this
    override fun instant(): Instant = now
}

/** A puzzle-list entry for tests. */
fun summary(
    id: String,
    date: String? = null,
    difficulty: Difficulty = Difficulty.EASY,
    category: String? = null,
    status: PuzzleStatus = PuzzleStatus.NOT_STARTED,
    elapsedMillis: Long = 0,
) = PuzzleSummary(id, "Puzzle $id", date?.let(LocalDate::parse), difficulty, category, status, elapsedMillis)

/** Runs viewModelScope coroutines immediately on the test thread. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
