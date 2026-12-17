package com.emd.crossworddaily.feature.home

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emd.crossworddaily.core.data.model.PuzzleStatus
import com.emd.crossworddaily.core.data.model.Solve
import com.emd.crossworddaily.core.data.testing.FakePuzzleRepository
import com.emd.crossworddaily.core.data.testing.MainDispatcherRule
import com.emd.crossworddaily.core.data.testing.TestClock
import com.emd.crossworddaily.core.data.testing.summary
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TodayTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    private val repository = FakePuzzleRepository()
    private val clock = TestClock(Instant.parse("2026-12-18T09:00:00Z"))

    @Test
    fun `shows today's puzzles and the streak`() = runTest {
        repository.summaries.value = listOf(
            summary("e", "2026-12-18", Difficulty.EASY, status = PuzzleStatus.SOLVED, elapsedMillis = 65_000),
            summary("m", "2026-12-18", Difficulty.MEDIUM),
            summary("old", "2026-12-17"),
        )
        repository.solves.value = listOf(
            Solve("x", LocalDate.of(2026, 12, 17), Difficulty.EASY, Instant.parse("2026-12-17T10:00:00Z"), 1, 0),
            Solve("e", LocalDate.of(2026, 12, 18), Difficulty.EASY, Instant.parse("2026-12-18T08:00:00Z"), 1, 0),
        )
        val vm = HomeViewModel(repository, clock)
        val state = vm.uiState.filter { !it.loading }.first()
        assertThat(state.puzzles.map { it.id }).containsExactly("e", "m")
        assertThat(state.streak).isEqualTo(2)
        assertThat(state.olderDate).isNull()

        var opened: String? = null
        compose.setContent { TodayScreen(state, onPuzzleClick = { opened = it }, onCategoryClick = {}) }
        compose.onNodeWithTag("streak").assertTextContains("2").assertTextContains("day streak", substring = true)
        compose.onNodeWithText("Solved in 1:05").assertExists()
        compose.onNodeWithTag("puzzle-m").performScrollTo().performClick()
        assertThat(opened).isEqualTo("m")
    }

    @Test
    fun `falls back to the latest earlier puzzles and says so`() = runTest {
        repository.summaries.value = listOf(summary("old", "2026-12-16"))
        val state = HomeViewModel(repository, clock).uiState.filter { !it.loading }.first()

        assertThat(state.olderDate).isEqualTo(LocalDate.of(2026, 12, 16))
        compose.setContent { TodayScreen(state, onPuzzleClick = {}, onCategoryClick = {}) }
        compose.onNodeWithText("aren't ready yet", substring = true).assertExists()
    }

    @Test
    fun `onboarding walks through to the end`() {
        var finished = false
        compose.setContent { OnboardingScreen(onFinished = { finished = true }) }
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Get started").performClick()
        assertThat(finished).isTrue()
    }
}
