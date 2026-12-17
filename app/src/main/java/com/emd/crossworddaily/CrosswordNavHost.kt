package com.emd.crossworddaily

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.emd.crossworddaily.feature.puzzle.navigateToPuzzle
import com.emd.crossworddaily.feature.puzzle.puzzleScreen
import com.emd.crossworddaily.ui.placeholder.PuzzleListScreen
import kotlinx.serialization.Serializable

/** Temporary start destination until the Home screen (Day 8). */
@Serializable
object PuzzleListRoute

/**
 * The app's screens and how they connect. Each feature module contributes its own
 * destinations (e.g. puzzleScreen), so the app only wires them together.
 */
@Composable
fun CrosswordNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = PuzzleListRoute) {
        composable<PuzzleListRoute> {
            PuzzleListScreen(onPuzzleClick = navController::navigateToPuzzle)
        }
        puzzleScreen(onBack = navController::popBackStack)
    }
}
