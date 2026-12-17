package com.emd.crossworddaily.feature.puzzle

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.emd.crossworddaily.core.ui.theme.CrosswordDailyTheme

/** Connects the screen to its ViewModel. */
@Composable
internal fun PuzzleRoute(onBack: () -> Unit, viewModel: PuzzleViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PuzzleScreen(
        state = state,
        actions = PuzzleActions(
            onBack = onBack,
            onCellTapped = viewModel::onCellTapped,
            onLetter = viewModel::onLetter,
            onBackspace = viewModel::onBackspace,
            onToggleDirection = viewModel::onToggleDirection,
            onNextClue = viewModel::onNextClue,
            onPreviousClue = viewModel::onPreviousClue,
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
)

/**
 * The puzzle screen. Stateless: it draws [state] and reports taps through [actions],
 * which makes it easy to preview and to test without a ViewModel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleScreen(state: PuzzleUiState, actions: PuzzleActions) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = (state as? PuzzleUiState.Playing)?.title.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (state) {
                PuzzleUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                PuzzleUiState.NotFound -> Text("This puzzle isn't available.", Modifier.align(Alignment.Center))
                is PuzzleUiState.Playing -> PlayingContent(state.game, actions)
            }
        }
    }
}

@Composable
private fun PlayingContent(game: PlayState, actions: PuzzleActions) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Column(
        Modifier
            .fillMaxSize()
            .focusRequester(focus)
            .focusable()
            .onPreviewKeyEvent { event -> handleHardwareKey(event, actions) },
    ) {
        CrosswordGrid(
            game = game,
            onCellTapped = actions.onCellTapped,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp),
        )
        ClueBar(
            clue = game.currentClue,
            onPrevious = actions.onPreviousClue,
            onNext = actions.onNextClue,
            onToggleDirection = actions.onToggleDirection,
        )
        CrosswordKeyboard(onLetter = actions.onLetter, onBackspace = actions.onBackspace)
    }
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
            state = PuzzleUiState.Playing(puzzle.title, PlayState.start(puzzle).type('T').type('R')),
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
