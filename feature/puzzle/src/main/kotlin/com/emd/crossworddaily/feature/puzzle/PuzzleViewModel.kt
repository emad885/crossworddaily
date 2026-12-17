package com.emd.crossworddaily.feature.puzzle

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emd.crossworddaily.core.data.PuzzleRepository
import com.emd.crossworddaily.core.data.settings.SettingsRepository
import com.emd.crossworddaily.core.puzzle.PlayState
import com.emd.crossworddaily.core.puzzle.Position
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface PuzzleUiState {
    data object Loading : PuzzleUiState
    data object NotFound : PuzzleUiState
    data class Playing(val title: String, val game: PlayState) : PuzzleUiState
}

/**
 * Holds the game in progress for the puzzle screen. The grid rules all live in
 * [PlayState]; this class loads the puzzle, applies player actions, and (from Day 6)
 * saves progress.
 */
@HiltViewModel
class PuzzleViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val puzzleRepository: PuzzleRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    // Navigation stores PuzzleRoute's properties in SavedStateHandle under their names.
    private val puzzleId: String = checkNotNull(savedStateHandle["puzzleId"]) { "Missing puzzleId" }

    private val _uiState = MutableStateFlow<PuzzleUiState>(PuzzleUiState.Loading)
    val uiState: StateFlow<PuzzleUiState> = _uiState.asStateFlow()

    private val skipFilledSquares: StateFlow<Boolean> = settingsRepository.settings
        .map { it.skipFilledSquares }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        viewModelScope.launch {
            val puzzle = puzzleRepository.getPuzzle(puzzleId)
            _uiState.value = if (puzzle == null) {
                PuzzleUiState.NotFound
            } else {
                PuzzleUiState.Playing(puzzle.title, PlayState.start(puzzle))
            }
        }
    }

    fun onCellTapped(position: Position) = updateGame { it.select(position) }
    fun onLetter(letter: Char) = updateGame { it.type(letter, skipFilledSquares.value) }
    fun onBackspace() = updateGame { it.backspace() }
    fun onToggleDirection() = updateGame { it.toggleDirection() }
    fun onNextClue() = updateGame { it.nextClue() }
    fun onPreviousClue() = updateGame { it.previousClue() }

    private fun updateGame(action: (PlayState) -> PlayState) {
        _uiState.update { state ->
            if (state is PuzzleUiState.Playing) state.copy(game = action(state.game)) else state
        }
    }
}
