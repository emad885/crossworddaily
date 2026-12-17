package com.emd.crossworddaily.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emd.crossworddaily.core.data.PuzzleRepository
import com.emd.crossworddaily.core.data.model.CategorySummary
import com.emd.crossworddaily.core.data.model.PuzzleSummary
import com.emd.crossworddaily.core.data.stats.StatsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val loading: Boolean = true,
    val today: LocalDate,
    /** The newest daily set: today's, or the latest earlier one if today's isn't available. */
    val puzzles: List<PuzzleSummary> = emptyList(),
    val streak: Int = 0,
    val categories: List<CategorySummary> = emptyList(),
) {
    /** Date of the puzzles shown, when it isn't today. */
    val olderDate: LocalDate? get() = puzzles.firstOrNull()?.date?.takeIf { it != today }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    repository: PuzzleRepository,
    clock: Clock,
) : ViewModel() {
    private val today = LocalDate.now(clock)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeLatestDaily(today),
        repository.observeSolves(),
        repository.observeCategories(),
    ) { puzzles, solves, categories ->
        HomeUiState(
            loading = false,
            today = today,
            puzzles = puzzles,
            streak = StatsCalculator.calculate(solves, today, clock.zone).currentStreak,
            categories = categories,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState(today = today))
}
