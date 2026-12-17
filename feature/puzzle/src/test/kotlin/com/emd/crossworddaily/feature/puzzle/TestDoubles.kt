package com.emd.crossworddaily.feature.puzzle

import com.emd.crossworddaily.core.data.HintBalance
import com.emd.crossworddaily.core.data.HintRepository
import com.emd.crossworddaily.core.data.ProgressRepository
import com.emd.crossworddaily.core.data.PuzzleRepository
import com.emd.crossworddaily.core.data.model.SavedGame
import com.emd.crossworddaily.core.data.model.PuzzleSummary
import com.emd.crossworddaily.core.data.settings.Settings
import com.emd.crossworddaily.core.data.settings.SettingsRepository
import com.emd.crossworddaily.core.data.settings.ThemeMode
import com.emd.crossworddaily.core.puzzle.PlayState
import com.emd.crossworddaily.core.puzzle.Position
import com.emd.crossworddaily.core.puzzle.Puzzle
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

class FakePuzzleRepository(private vararg val puzzles: Puzzle) : PuzzleRepository {
    override fun observeAll(): Flow<List<PuzzleSummary>> = flowOf(emptyList())
    override fun observeLatestDaily(date: LocalDate): Flow<List<PuzzleSummary>> = flowOf(emptyList())
    override suspend fun getPuzzle(id: String): Puzzle? = puzzles.firstOrNull { it.id == id }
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
}

/** Runs viewModelScope coroutines immediately on the test thread. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
