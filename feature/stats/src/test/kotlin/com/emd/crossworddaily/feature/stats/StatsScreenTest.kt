package com.emd.crossworddaily.feature.stats

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.emd.crossworddaily.core.data.model.Solve
import com.emd.crossworddaily.core.data.testing.FakePuzzleRepository
import com.emd.crossworddaily.core.data.testing.MainDispatcherRule
import com.emd.crossworddaily.core.data.testing.TestClock
import com.emd.crossworddaily.core.puzzle.Difficulty
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StatsScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test
    fun `shows streaks and per-difficulty times`() = runTest {
        val repository = FakePuzzleRepository()
        repository.solves.value = listOf(
            Solve("a", LocalDate.of(2026, 12, 17), Difficulty.EASY, Instant.parse("2026-12-17T10:00:00Z"), 90_000, 1),
            Solve("b", LocalDate.of(2026, 12, 18), Difficulty.HARD, Instant.parse("2026-12-18T08:00:00Z"), 600_000, 0),
        )
        val state = StatsViewModel(repository, TestClock()).uiState.filter { it.stats != null }.first()

        compose.setContent { StatsScreen(state) }
        compose.onNodeWithTag("current-streak").assertTextContains("2")
        for (text in listOf("Avg 1:30 · Best 1:30", "Avg 10:00 · Best 10:00", "0.5")) {
            compose.onNodeWithTag("stats").performScrollToNode(hasText(text))
            compose.onNodeWithText(text).assertExists()
        }
    }
}
