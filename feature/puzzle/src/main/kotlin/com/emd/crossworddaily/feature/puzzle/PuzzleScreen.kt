package com.emd.crossworddaily.feature.puzzle

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.emd.crossworddaily.core.data.HintBalance
import com.emd.crossworddaily.core.data.HintRepository
import com.emd.crossworddaily.core.puzzle.Clue
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emd.crossworddaily.core.puzzle.PlayState
import com.emd.crossworddaily.core.puzzle.Position
import com.emd.crossworddaily.core.puzzle.PuzzleParser
import com.emd.crossworddaily.core.ui.R
import com.emd.crossworddaily.core.ui.component.formatElapsed
import com.emd.crossworddaily.core.ui.component.shareText
import com.emd.crossworddaily.core.ui.theme.CrosswordDailyTheme

/** Connects the screen to its ViewModel. */
@Composable
internal fun PuzzleRoute(
    onBack: () -> Unit,
    hooks: PuzzleHooks = PuzzleHooks(),
    viewModel: PuzzleViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val elapsed by viewModel.elapsedMillis.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hintBalance by viewModel.hintBalance.collectAsStateWithLifecycle()

    // The timer runs only while the screen is visible; leaving it also saves.
    LifecycleResumeEffect(viewModel) {
        viewModel.onScreenResumed()
        onPauseOrDispose { viewModel.onScreenPaused() }
    }

    // Leaving a puzzle solved in this visit is when an (occasional) interstitial may show.
    val solvedNow = (state as? PuzzleUiState.Playing)?.solvedThisSession == true
    val leave = {
        if (solvedNow) hooks.onLeftSolvedPuzzle()
        onBack()
    }
    BackHandler(enabled = solvedNow, onBack = leave)
    LaunchedEffect(solvedNow) { if (solvedNow) hooks.onSolved() }

    PuzzleScreen(
        state = state,
        elapsedMillis = elapsed,
        showTimer = settings.showTimer,
        hintBalance = hintBalance,
        canWatchAdForHints = hooks.rewardedAdReady,
        actions = PuzzleActions(
            onBack = leave,
            onWatchAdForHints = { hooks.showRewardedAd(viewModel::onRewardEarned) },
            onCellTapped = viewModel::onCellTapped,
            onLetter = viewModel::onLetter,
            onBackspace = viewModel::onBackspace,
            onToggleDirection = viewModel::onToggleDirection,
            onNextClue = viewModel::onNextClue,
            onPreviousClue = viewModel::onPreviousClue,
            onClueSelected = viewModel::onClueSelected,
            onMessageShown = viewModel::onMessageShown,
            onExplanationDismissed = viewModel::onExplanationDismissed,
            onCheckSquare = viewModel::onCheckSquare,
            onCheckWord = viewModel::onCheckWord,
            onCheckPuzzle = viewModel::onCheckPuzzle,
            onRevealSquare = viewModel::onRevealSquare,
            onRevealWord = viewModel::onRevealWord,
            onShowCompletion = viewModel::onShowCompletion,
            onDismissCompletion = viewModel::onDismissCompletion,
        ),
    )
}

/** Everything the player can do on the puzzle screen. */
data class PuzzleActions(
    val onBack: () -> Unit = {},
    val onCellTapped: (Position) -> Unit = {},
    val onLetter: (Char) -> Unit = {},
    val onBackspace: () -> Unit = {},
    val onToggleDirection: () -> Unit = {},
    val onNextClue: () -> Unit = {},
    val onPreviousClue: () -> Unit = {},
    val onClueSelected: (Clue) -> Unit = {},
    val onMessageShown: () -> Unit = {},
    val onExplanationDismissed: () -> Unit = {},
    val onCheckSquare: () -> Unit = {},
    val onCheckWord: () -> Unit = {},
    val onCheckPuzzle: () -> Unit = {},
    val onRevealSquare: () -> Unit = {},
    val onRevealWord: () -> Unit = {},
    val onWatchAdForHints: () -> Unit = {},
    val onShowCompletion: () -> Unit = {},
    val onDismissCompletion: () -> Unit = {},
)

/**
 * The puzzle screen. Stateless: it draws [state] and reports taps through [actions],
 * which makes it easy to preview and to test without a ViewModel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleScreen(
    state: PuzzleUiState,
    actions: PuzzleActions,
    elapsedMillis: Long = 0,
    showTimer: Boolean = true,
    hintBalance: HintBalance = HintBalance(HintRepository.DAILY_FREE, unlimited = false),
    canWatchAdForHints: Boolean = false,
) {
    val playing = state as? PuzzleUiState.Playing
    if (playing != null && playing.showCompletion) {
        val context = LocalContext.current
        CompletionContent(
            title = playing.title,
            elapsedMillis = elapsedMillis,
            hintsUsed = playing.hintsUsed,
            clues = playing.game.puzzle.clues,
            onShare = { context.shareText(shareText(playing.title, elapsedMillis, playing.hintsUsed)) },
            onViewGrid = actions.onDismissCompletion,
            onDone = actions.onBack,
        )
        return
    }

    var showClueList by rememberSaveable { mutableStateOf(false) }
    var showHints by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(playing?.message) {
        val message = playing?.message ?: return@LaunchedEffect
        actions.onMessageShown()
        snackbar.showSnackbar(message.text)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = playing?.title.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                },
                actions = {
                    if (playing != null) {
                        if (showTimer) {
                            Text(
                                formatElapsed(elapsedMillis),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 8.dp).testTag("timer"),
                            )
                        }
                        if (!playing.solved) {
                            IconButton(onClick = { showHints = true }) {
                                Icon(painterResource(R.drawable.ic_lightbulb), contentDescription = "Hints")
                            }
                        }
                        IconButton(onClick = { showClueList = true }) {
                            Icon(painterResource(R.drawable.ic_list), contentDescription = "All clues")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (state) {
                PuzzleUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                PuzzleUiState.NotFound -> Text("This puzzle isn't available.", Modifier.align(Alignment.Center))
                is PuzzleUiState.Playing -> PlayingContent(state, elapsedMillis, actions)
            }
        }
    }

    if (playing != null && showHints) {
        HintSheet(
            balance = hintBalance,
            actions = actions,
            canWatchAdForHints = canWatchAdForHints,
            onDismiss = { showHints = false },
        )
    }

    playing?.explanation?.let { clue ->
        AlertDialog(
            onDismissRequest = actions.onExplanationDismissed,
            confirmButton = { TextButton(onClick = actions.onExplanationDismissed) { Text("Got it") } },
            title = { Text("${clue.label}: ${clue.answer}") },
            text = { Text(clue.explanation) },
        )
    }

    if (playing != null && showClueList) {
        ClueListSheet(
            game = playing.game,
            onClueSelected = {
                actions.onClueSelected(it)
                showClueList = false
            },
            onDismiss = { showClueList = false },
        )
    }
}

@Composable
private fun PlayingContent(state: PuzzleUiState.Playing, elapsedMillis: Long, actions: PuzzleActions) {
    val game = state.game
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .focusRequester(focus)
            .focusable()
            .onPreviewKeyEvent { event -> !state.solved && handleHardwareKey(event, actions) },
    ) {
        // Tablets and landscape: grid on the left, clues and keyboard on the right.
        val wide = maxWidth >= 600.dp && maxWidth > maxHeight
        val panelWidth = minOf(440.dp, maxWidth * 0.45f)
        val roomForClueList = maxHeight >= 480.dp // tablets; not phones in landscape
        val bottom: @Composable () -> Unit = {
            if (state.solved) {
                SolvedBar(elapsedMillis = elapsedMillis, onShowResults = actions.onShowCompletion)
            } else {
                CrosswordKeyboard(onLetter = actions.onLetter, onBackspace = actions.onBackspace)
            }
        }
        val clueBar: @Composable () -> Unit = {
            ClueBar(
                clue = game.currentClue,
                onPrevious = actions.onPreviousClue,
                onNext = actions.onNextClue,
                onToggleDirection = actions.onToggleDirection,
            )
        }
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                CrosswordGrid(
                    game = game,
                    onCellTapped = actions.onCellTapped,
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(12.dp),
                )
                Column(Modifier.width(panelWidth).fillMaxHeight()) {
                    clueBar()
                    if (roomForClueList) {
                        ClueList(game, actions.onClueSelected, Modifier.weight(1f).testTag("clue-panel"))
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    bottom()
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                CrosswordGrid(
                    game = game,
                    onCellTapped = actions.onCellTapped,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp),
                )
                clueBar()
                bottom()
            }
        }
    }
}

/** Replaces the keyboard once the puzzle is solved. */
@Composable
private fun SolvedBar(elapsedMillis: Long, onShowResults: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Solved in ${formatElapsed(elapsedMillis)}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Button(onClick = onShowResults) { Text("Results") }
        }
    }
}

private fun Context.shareText(text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, null))
}

/**
 * Physical keyboards (tablets, Chromebooks, the emulator): letters type, Backspace deletes,
 * Space switches direction, Tab / Shift+Tab move between clues.
 */
private fun handleHardwareKey(event: KeyEvent, actions: PuzzleActions): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    when (event.key) {
        Key.Backspace, Key.Delete -> actions.onBackspace()
        Key.Spacebar -> actions.onToggleDirection()
        Key.Tab -> if (event.isShiftPressed) actions.onPreviousClue() else actions.onNextClue()
        else -> {
            val ch = event.utf16CodePoint.toChar()
            if (!ch.isLetter() || ch.uppercaseChar() !in 'A'..'Z') return false
            actions.onLetter(ch)
        }
    }
    return true
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun PuzzleScreenPreview() {
    val puzzle = PuzzleParser.parse(PREVIEW_PUZZLE_JSON)
    CrosswordDailyTheme {
        PuzzleScreen(
            state = PuzzleUiState.Playing(puzzle.title, puzzle.difficulty, PlayState.start(puzzle).type('T').type('R')),
            actions = PuzzleActions(),
        )
    }
}

private const val PREVIEW_PUZZLE_JSON = """
{ "schemaVersion": 1, "id": "preview", "title": "Preview Mini", "difficulty": "EASY", "author": "Preview",
  "grid": ["TRY#", "HOOF", "YOGI", "#MAX"],
  "clues": [
    { "number": 1, "direction": "ACROSS", "answer": "TRY", "clue": "Make an attempt", "explanation": "e" },
    { "number": 4, "direction": "ACROSS", "answer": "HOOF", "clue": "Horse's foot", "explanation": "e" },
    { "number": 6, "direction": "ACROSS", "answer": "YOGI", "clue": "Master of a meditative discipline", "explanation": "e" },
    { "number": 7, "direction": "ACROSS", "answer": "MAX", "clue": "Upper limit, informally", "explanation": "e" },
    { "number": 1, "direction": "DOWN", "answer": "THY", "clue": "\"Your\", in old poetry", "explanation": "e" },
    { "number": 2, "direction": "DOWN", "answer": "ROOM", "clue": "Kitchen or bedroom, for example", "explanation": "e" },
    { "number": 3, "direction": "DOWN", "answer": "YOGA", "clue": "Practice featuring the downward dog pose", "explanation": "e" },
    { "number": 5, "direction": "DOWN", "answer": "FIX", "clue": "Repair", "explanation": "e" }
  ] }
"""
