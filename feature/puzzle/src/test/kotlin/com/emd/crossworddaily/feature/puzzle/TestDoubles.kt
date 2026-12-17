package com.emd.crossworddaily.feature.puzzle

import com.emd.crossworddaily.core.data.PuzzleRepository
import com.emd.crossworddaily.core.data.model.PuzzleSummary
import com.emd.crossworddaily.core.data.settings.Settings
import com.emd.crossworddaily.core.data.settings.SettingsRepository
import com.emd.crossworddaily.core.data.settings.ThemeMode
import com.emd.crossworddaily.core.puzzle.Puzzle
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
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
class MainDispatcherRule : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(UnconfinedTestDispatcher())
    override fun finished(description: Description) = Dispatchers.resetMain()
}
