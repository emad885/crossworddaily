package com.emd.crossworddaily.feature.puzzle

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emd.crossworddaily.core.data.ProgressRepository
import com.emd.crossworddaily.core.data.PuzzleRepository
import com.emd.crossworddaily.core.data.settings.Settings
import com.emd.crossworddaily.core.data.settings.SettingsRepository
import com.emd.crossworddaily.core.data.toPlayState
import com.emd.crossworddaily.core.puzzle.Clue
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.puzzle.PlayState
import com.emd.crossworddaily.core.puzzle.Position
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface PuzzleUiState {
    data object Loading : PuzzleUiState
    data object NotFound : PuzzleUiState

    data class Playing(
        val title: String,
        val difficulty: Difficulty,
        val game: PlayState,
        val hintsUsed: Int = 0,
        /** True once the puzzle has been solved; the grid then becomes read-only. */
        val solved: Boolean = false,
        /** The completion screen is showing. */
        val showCompletion: Boolean = false,
        /** Every square is filled but something is wrong: tell the player once. */
        val showNotQuiteNotice: Boolean = false,
    ) : PuzzleUiState
}

/**
 * Runs one puzzle: loads it (restoring any saved game), applies player actions to the
 * [PlayState], keeps the solve timer, saves progress, and detects completion.
 *
 * Saving: every change schedules a save half a second later (typing quickly causes one
 * write, not one per letter). Leaving the screen and solving save immediately.
 */
@HiltViewModel
class PuzzleViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val puzzleRepository: PuzzleRepository,
    private val progressRepository: ProgressRepository,
    settingsRepository: SettingsRepository,
    private val timeSource: TimeSource,
) : ViewModel() {

    // Navigation stores PuzzleRoute's properties in SavedStateHandle under their names.
    private val puzzleId: String = checkNotNull(savedStateHandle["puzzleId"]) { "Missing puzzleId" }

    private val _uiState = MutableStateFlow<PuzzleUiState>(PuzzleUiState.Loading)
    val uiState: StateFlow<PuzzleUiState> = _uiState.asStateFlow()

    val settings: StateFlow<Settings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    // --- Timer --------------------------------------------------------------------------
    // Kept apart from uiState so the once-a-second tick only redraws the timer text.
    private val _elapsedMillis = MutableStateFlow(0L)
    val elapsedMillis: StateFlow<Long> = _elapsedMillis.asStateFlow()

    private var elapsedBeforeResume = 0L
    private var runningSince: TimeMark? = null
    private var screenResumed = false
    private var ticker: Job? = null

    // --- Saving -------------------------------------------------------------------------
    private var hasSave = false
    private val saveRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    init {
        viewModelScope.launch { load() }
        viewModelScope.launch {
            saveRequests.collectLatest {
                delay(SAVE_DELAY_MS)
                persist()
            }
        }
    }

    private suspend fun load() {
        val puzzle = puzzleRepository.getPuzzle(puzzleId)
        if (puzzle == null) {
            _uiState.value = PuzzleUiState.NotFound
            return
        }
        val saved = progressRepository.load(puzzle)
        hasSave = saved != null
        elapsedBeforeResume = saved?.elapsedMillis ?: 0
        _elapsedMillis.value = elapsedBeforeResume
        _uiState.value = PuzzleUiState.Playing(
            title = puzzle.title,
            difficulty = puzzle.difficulty,
            game = saved?.toPlayState(puzzle) ?: PlayState.start(puzzle),
            hintsUsed = saved?.hintsUsed ?: 0,
            solved = saved?.completedAt != null,
        )
        if (screenResumed) startTimer()
    }

    // --- Lifecycle (called by the screen) -----------------------------------------------

    fun onScreenResumed() {
        screenResumed = true
        startTimer()
    }

    fun onScreenPaused() {
        screenResumed = false
        stopTimer()
        viewModelScope.launch { persist() }
    }

    // --- Player actions -----------------------------------------------------------------

    fun onCellTapped(position: Position) = updateGame(edits = false) { it.select(position) }
    fun onToggleDirection() = updateGame(edits = false) { it.toggleDirection() }
    fun onNextClue() = updateGame(edits = false) { it.nextClue() }
    fun onPreviousClue() = updateGame(edits = false) { it.previousClue() }
    fun onClueSelected(clue: Clue) = updateGame(edits = false) { it.selectClue(clue) }
    fun onLetter(letter: Char) = updateGame(edits = true) { it.type(letter, settings.value.skipFilledSquares) }
    fun onBackspace() = updateGame(edits = true) { it.backspace() }

    fun onNoticeShown() = updatePlaying { it.copy(showNotQuiteNotice = false) }
    fun onShowCompletion() = updatePlaying { it.copy(showCompletion = true) }
    fun onDismissCompletion() = updatePlaying { it.copy(showCompletion = false) }

    // --- Internals ----------------------------------------------------------------------

    private fun updateGame(edits: Boolean, action: (PlayState) -> PlayState) {
        val before = _uiState.value as? PuzzleUiState.Playing ?: return
        if (edits && before.solved) return // the grid is read-only once solved

        val game = action(before.game)
        if (game == before.game) return
        var next = before.copy(game = game)
        if (edits && !before.solved && game.isSolved) {
            stopTimer()
            next = next.copy(solved = true, showCompletion = true)
        } else if (edits && game.isFilled && !game.isSolved && !before.game.isFilled) {
            next = next.copy(showNotQuiteNotice = true)
        }
        _uiState.value = next

        if (edits) {
            hasSave = true
            if (next.solved) viewModelScope.launch { persist() } else saveRequests.tryEmit(Unit)
        }
    }

    private fun updatePlaying(change: (PuzzleUiState.Playing) -> PuzzleUiState.Playing) =
        _uiState.update { if (it is PuzzleUiState.Playing) change(it) else it }

    private fun currentElapsed(): Long =
        elapsedBeforeResume + (runningSince?.elapsedNow()?.inWholeMilliseconds ?: 0)

    private fun startTimer() {
        val state = _uiState.value as? PuzzleUiState.Playing ?: return
        if (state.solved || runningSince != null) return
        runningSince = timeSource.markNow()
        ticker = viewModelScope.launch {
            while (isActive) {
                val now = currentElapsed()
                _elapsedMillis.value = now
                delay(1000 - now % 1000) // tick on whole seconds
            }
        }
    }

    private fun stopTimer() {
        elapsedBeforeResume = currentElapsed()
        runningSince = null
        ticker?.cancel()
        ticker = null
        _elapsedMillis.value = elapsedBeforeResume
    }

    private suspend fun persist() {
        val state = _uiState.value as? PuzzleUiState.Playing ?: return
        if (!hasSave) return // opening a puzzle without playing doesn't mark it as started
        progressRepository.save(state.game, elapsedMillis = currentElapsed(), hintsUsed = state.hintsUsed)
    }

    private companion object {
        const val SAVE_DELAY_MS = 500L
    }
}
