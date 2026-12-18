package com.emd.crossworddaily.feature.puzzle

import com.emd.crossworddaily.core.ui.component.label
import com.emd.crossworddaily.core.puzzle.Puzzle
import com.emd.crossworddaily.core.data.model.PuzzleSummary
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import kotlinx.coroutines.flow.first
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emd.crossworddaily.core.data.HintBalance
import com.emd.crossworddaily.core.data.HintRepository
import com.emd.crossworddaily.core.data.PRACTICE_ID_PREFIX
import com.emd.crossworddaily.core.data.PracticeRepository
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
        /** A one-off message to show (snackbar), cleared with onMessageShown(). */
        val message: PuzzleMessage? = null,
        /** Solved during this visit (not a puzzle that was already solved when opened). */
        val solvedThisSession: Boolean = false,
        /** After revealing a word: the clue whose explanation to show. */
        val explanation: Clue? = null,
        /** A practice puzzle (built on the phone): the solved screen offers another one. */
        val isPractice: Boolean = false,
        /** The next practice puzzle is being built. */
        val buildingNext: Boolean = false,
        /** The next unsolved puzzle from the same day or pack, offered on the solved screen. */
        val next: NextPuzzle? = null,
    ) : PuzzleUiState
}

/** A puzzle to offer after this one: its id and a short name such as "Medium" or "Hard 1". */
data class NextPuzzle(val id: String, val label: String)

enum class PuzzleMessage(val text: String) {
    NOT_QUITE("Not quite – some squares are wrong."),
    ALL_CORRECT_SO_FAR("Everything you've entered is correct so far."),
    ALREADY_CORRECT("That's already correct."),
    OUT_OF_HINTS("You're out of hints for today."),
    HINTS_EARNED("Thanks for watching! +${HintRepository.REWARDED_AD_TOKENS} hints."),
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
    private val practiceRepository: PracticeRepository,
    settingsRepository: SettingsRepository,
    private val hintRepository: HintRepository,
    private val timeSource: TimeSource,
) : ViewModel() {

    // Navigation stores PuzzleRoute's properties in SavedStateHandle under their names.
    private val puzzleId: String = checkNotNull(savedStateHandle["puzzleId"]) { "Missing puzzleId" }

    private val _uiState = MutableStateFlow<PuzzleUiState>(PuzzleUiState.Loading)
    val uiState: StateFlow<PuzzleUiState> = _uiState.asStateFlow()

    val settings: StateFlow<Settings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    val hintBalance: StateFlow<HintBalance> = hintRepository.balance
        .stateIn(viewModelScope, SharingStarted.Eagerly, HintBalance(0, unlimited = false))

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
            isPractice = puzzleId.startsWith(PRACTICE_ID_PREFIX),
            next = if (puzzleId.startsWith(PRACTICE_ID_PREFIX)) null else findNext(puzzle),
        )
        if (screenResumed) startTimer()
    }

    /** The easiest unsolved puzzle from the same pack, or from the same day for a daily. */
    private suspend fun findNext(puzzle: Puzzle): NextPuzzle? {
        val siblings = when {
            puzzle.category != null -> puzzleRepository.observeCategory(puzzle.category!!).first()
            puzzle.date != null -> puzzleRepository.observeLatestDaily(puzzle.date!!).first().filter { it.date == puzzle.date }
            else -> return null
        }
        val next = siblings
            .filter { it.id != puzzle.id && it.status != PuzzleStatus.SOLVED }
            .minWithOrNull(compareBy<PuzzleSummary> { it.difficulty }.thenBy { it.title })
            ?: return null
        // Pack titles look like "Science · Medium 1"; daily ones are named by difficulty.
        val label = if (puzzle.category != null) next.title.substringAfter(" · ") else next.difficulty.label()
        return NextPuzzle(next.id, label)
    }

    /** Builds another practice puzzle at the same difficulty and hands its id to [open]. */
    fun onNextPractice(open: (String) -> Unit) {
        val playing = _uiState.value as? PuzzleUiState.Playing ?: return
        if (!playing.isPractice || playing.buildingNext) return
        _uiState.update { (it as? PuzzleUiState.Playing)?.copy(buildingNext = true) ?: it }
        viewModelScope.launch {
            val id = practiceRepository.newPuzzle(playing.difficulty)
            _uiState.update { (it as? PuzzleUiState.Playing)?.copy(buildingNext = false) ?: it }
            id?.let(open)
        }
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

    /** The player watched a rewarded ad to the end. */
    fun onRewardEarned() {
        viewModelScope.launch {
            hintRepository.grant(HintRepository.REWARDED_AD_TOKENS)
            updatePlaying { it.copy(message = PuzzleMessage.HINTS_EARNED) }
        }
    }

    fun onMessageShown() = updatePlaying { it.copy(message = null) }
    fun onExplanationDismissed() = updatePlaying { it.copy(explanation = null) }

    // --- Hints --------------------------------------------------------------------------
    // Checking is free; reveals cost tokens. Every hint counts towards "hints used".

    fun onCheckSquare() = check { it.checkSquare() to listOf(it.cursor) }
    fun onCheckWord() = check { it.checkWord() to it.currentClue.cells }
    fun onCheckPuzzle() = check { it.checkPuzzle() to it.puzzle.grid.letterPositions }

    fun onRevealSquare() = reveal(HintRepository.REVEAL_SQUARE_COST, explain = false) { listOf(it.cursor) to it.revealSquare() }
    fun onRevealWord() = reveal(HintRepository.REVEAL_WORD_COST, explain = true) { it.currentClue.cells to it.revealWord() }

    private fun check(action: (PlayState) -> Pair<PlayState, Collection<Position>>) {
        val before = _uiState.value as? PuzzleUiState.Playing ?: return
        if (before.solved) return
        val (game, checked) = action(before.game)
        val message = if (before.game.wrongAmong(checked).isEmpty()) PuzzleMessage.ALL_CORRECT_SO_FAR else null
        applyChange(before, game, hintUsed = true, message = message)
    }

    private fun reveal(cost: Int, explain: Boolean, action: (PlayState) -> Pair<Collection<Position>, PlayState>) {
        val before = _uiState.value as? PuzzleUiState.Playing ?: return
        if (before.solved) return
        val (positions, game) = action(before.game)
        if (positions.all { before.game.entries[it] == game.entries[it] }) {
            updatePlaying { it.copy(message = PuzzleMessage.ALREADY_CORRECT) }
            return
        }
        val clue = before.game.currentClue
        viewModelScope.launch {
            if (!hintRepository.spend(cost)) {
                updatePlaying { it.copy(message = PuzzleMessage.OUT_OF_HINTS) }
                return@launch
            }
            // Re-apply to the latest state: the player may have typed while we were spending.
            val current = _uiState.value as? PuzzleUiState.Playing ?: return@launch
            applyChange(current, action(current.game).second, hintUsed = true, explanation = clue.takeIf { explain })
        }
    }
    fun onShowCompletion() = updatePlaying { it.copy(showCompletion = true) }
    fun onDismissCompletion() = updatePlaying { it.copy(showCompletion = false) }

    // --- Internals ----------------------------------------------------------------------

    private fun updateGame(edits: Boolean, action: (PlayState) -> PlayState) {
        val before = _uiState.value as? PuzzleUiState.Playing ?: return
        if (edits && before.solved) return // the grid is read-only once solved
        val game = action(before.game)
        if (game == before.game) return
        if (edits) applyChange(before, game) else _uiState.value = before.copy(game = game)
    }

    /** Applies a change to the letters: detects solving / a full-but-wrong grid, then saves. */
    private fun applyChange(
        before: PuzzleUiState.Playing,
        game: PlayState,
        hintUsed: Boolean = false,
        message: PuzzleMessage? = null,
        explanation: Clue? = null,
    ) {
        var next = before.copy(
            game = game,
            hintsUsed = before.hintsUsed + if (hintUsed) 1 else 0,
            message = message ?: before.message,
            explanation = explanation ?: before.explanation,
        )
        if (!before.solved && game.isSolved) {
            stopTimer()
            next = next.copy(solved = true, solvedThisSession = true, showCompletion = explanation == null)
        } else if (game.isFilled && !game.isSolved && !before.game.isFilled) {
            next = next.copy(message = PuzzleMessage.NOT_QUITE)
        }
        _uiState.value = next

        hasSave = true
        if (next.solved) viewModelScope.launch { persist() } else saveRequests.tryEmit(Unit)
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
