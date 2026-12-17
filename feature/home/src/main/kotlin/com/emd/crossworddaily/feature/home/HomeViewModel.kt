package com.emd.crossworddaily.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emd.crossworddaily.core.data.PracticeRepository
import com.emd.crossworddaily.core.data.PracticeState
import com.emd.crossworddaily.core.data.PuzzleRepository
import com.emd.crossworddaily.core.data.model.CategorySummary
import com.emd.crossworddaily.core.data.model.PuzzleSummary
import com.emd.crossworddaily.core.data.stats.StatsCalculator
import com.emd.crossworddaily.core.puzzle.Difficulty
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val today: LocalDate,
    /** The newest daily set: today's, or the latest earlier one if today's isn't available. */
    val puzzles: List<PuzzleSummary> = emptyList(),
    val streak: Int = 0,
    val categories: List<CategorySummary> = emptyList(),
    val practice: PracticeState = PracticeState(),
    /** The practice difficulty being built right now, if any. */
    val buildingPractice: Difficulty? = null,
    /** Set when a practice puzzle couldn't be built; cleared on the next try. */
    val practiceFailed: Boolean = false,
) {
    /** Date of the puzzles shown, when it isn't today. */
    val olderDate: LocalDate? get() = puzzles.firstOrNull()?.date?.takeIf { it != today }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    repository: PuzzleRepository,
    private val practiceRepository: PracticeRepository,
    clock: Clock,
) : ViewModel() {
    private val today = LocalDate.now(clock)

    private data class PracticeUi(val building: Difficulty? = null, val failed: Boolean = false)

    private val practiceUi = MutableStateFlow(PracticeUi())

    init {
        viewModelScope.launch { practiceRepository.warmUp() }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeLatestDaily(today),
        repository.observeSolves(),
        repository.observeCategories(),
        practiceRepository.observe(),
        practiceUi,
    ) { puzzles, solves, categories, practice, ui ->
        HomeUiState(
            loading = false,
            today = today,
            puzzles = puzzles,
            streak = StatsCalculator.calculate(solves, today, clock.zone).currentStreak,
            categories = categories,
            practice = practice,
            buildingPractice = ui.building,
            practiceFailed = ui.failed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState(today = today))

    /** Builds a new practice puzzle at [difficulty] and hands its id to [open]. */
    fun newPractice(difficulty: Difficulty, open: (String) -> Unit) {
        if (practiceUi.value.building != null) return
        practiceUi.value = PracticeUi(building = difficulty)
        viewModelScope.launch {
            val id = practiceRepository.newPuzzle(difficulty)
            practiceUi.value = PracticeUi(failed = id == null)
            id?.let(open)
        }
    }
}
