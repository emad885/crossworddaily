package com.emd.crossworddaily.feature.puzzle

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** Navigation destination for solving one puzzle. Type-safe: the id travels as a real property. */
@Serializable
data class PuzzleRoute(val puzzleId: String)

fun NavController.navigateToPuzzle(puzzleId: String) = navigate(PuzzleRoute(puzzleId))

/** Adds the puzzle screen to the app's navigation graph. */
fun NavGraphBuilder.puzzleScreen(onBack: () -> Unit) {
    composable<PuzzleRoute> {
        PuzzleRoute(onBack = onBack)
    }
}
