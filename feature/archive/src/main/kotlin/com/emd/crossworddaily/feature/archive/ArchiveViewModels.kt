package com.emd.crossworddaily.feature.archive

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emd.crossworddaily.core.data.PuzzleRepository
import com.emd.crossworddaily.core.data.model.Category
import com.emd.crossworddaily.core.data.model.CategorySummary
import com.emd.crossworddaily.core.data.model.PuzzleSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ArchiveUiState(
    val loading: Boolean = true,
    val categories: List<CategorySummary> = emptyList(),
    /** Past daily puzzles grouped by date, newest date first. */
    val days: List<Pair<LocalDate, List<PuzzleSummary>>> = emptyList(),
)

@HiltViewModel
class ArchiveViewModel @Inject constructor(repository: PuzzleRepository, clock: Clock) : ViewModel() {
    val uiState: StateFlow<ArchiveUiState> = combine(
        repository.observeCategories(),
        repository.observeDailyArchive(LocalDate.now(clock)),
    ) { categories, daily ->
        ArchiveUiState(
            loading = false,
            categories = categories,
            days = daily.groupBy { it.date!! }.toList(), // already newest first
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ArchiveUiState())
}

data class CategoryUiState(val category: Category, val loading: Boolean = true, val puzzles: List<PuzzleSummary> = emptyList())

@HiltViewModel
class CategoryViewModel @Inject constructor(savedStateHandle: SavedStateHandle, repository: PuzzleRepository) : ViewModel() {
    private val category = Category.forId(checkNotNull(savedStateHandle.get<String>("categoryId")))

    val uiState: StateFlow<CategoryUiState> = repository.observeCategory(category.id)
        .map { CategoryUiState(category, loading = false, puzzles = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoryUiState(category))
}
