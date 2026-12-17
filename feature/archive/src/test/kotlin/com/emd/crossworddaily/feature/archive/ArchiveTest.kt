package com.emd.crossworddaily.feature.archive

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.emd.crossworddaily.core.data.model.Category
import com.emd.crossworddaily.core.data.model.CategorySummary
import com.emd.crossworddaily.core.data.testing.FakePuzzleRepository
import com.emd.crossworddaily.core.data.testing.MainDispatcherRule
import com.emd.crossworddaily.core.data.testing.TestClock
import com.emd.crossworddaily.core.data.testing.summary
import com.google.common.truth.Truth.assertThat
import java.time.LocalDate
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ArchiveTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    private val repository = FakePuzzleRepository()

    @Test
    fun `groups past puzzles by day and hides future ones`() = runTest {
        repository.summaries.value = listOf(
            summary("a", "2026-12-17"), summary("b", "2026-12-17"),
            summary("c", "2026-12-16"), summary("future", "2026-12-19"),
        )
        repository.categories.value = listOf(CategorySummary(Category.forId("science"), total = 4, solved = 1))

        val state = ArchiveViewModel(repository, TestClock()).uiState.filter { !it.loading }.first()

        assertThat(state.days.map { it.first }).containsExactly(LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 16)).inOrder()
        var category: String? = null
        compose.setContent { ArchiveScreen(state, onPuzzleClick = {}, onCategoryClick = { category = it }) }
        compose.onNodeWithText("1/4").assertExists()
        compose.onNodeWithTag("category-science").performClick()
        assertThat(category).isEqualTo("science")
    }

    @Test
    fun `a category lists its puzzles`() = runTest {
        repository.summaries.value = listOf(summary("s1", category = "science"), summary("a1", category = "animals"))
        val vm = CategoryViewModel(SavedStateHandle(mapOf("categoryId" to "science")), repository)

        val state = vm.uiState.filter { !it.loading }.first()

        assertThat(state.category.title).isEqualTo("Science")
        assertThat(state.puzzles.map { it.id }).containsExactly("s1")
    }
}
