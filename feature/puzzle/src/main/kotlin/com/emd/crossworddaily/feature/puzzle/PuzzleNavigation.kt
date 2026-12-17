package com.emd.crossworddaily.feature.puzzle

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

/** Navigation destination for solving one puzzle. Type-safe: the id travels as a real property. */
@Serializable
data class PuzzleRoute(val puzzleId: String)

fun NavController.navigateToPuzzle(puzzleId: String) = navigate(PuzzleRoute(puzzleId))

/** Opens another puzzle in place of the current one, so Back still returns to where the player came from. */
fun NavController.replacePuzzle(puzzleId: String) = navigate(PuzzleRoute(puzzleId)) {
    popUpTo<PuzzleRoute> { inclusive = true }
}

/**
 * Hooks the app provides, so this module doesn't depend on the ads SDK or permissions.
 *
 * @property rewardedAdReady whether a rewarded ad can be offered for extra hints.
 * @property showRewardedAd shows it; the callback runs only once the ad was watched.
 * @property onLeftSolvedPuzzle the player is leaving a puzzle they just solved
 *   (the moment an occasional interstitial may appear).
 * @property onSolved the player has just solved a puzzle (a good moment to offer reminders).
 */
data class PuzzleHooks(
    val rewardedAdReady: Boolean = false,
    val showRewardedAd: (onReward: () -> Unit) -> Unit = {},
    val onLeftSolvedPuzzle: () -> Unit = {},
    val onSolved: () -> Unit = {},
)

/** Adds the puzzle screen to the app's navigation graph. */
fun NavGraphBuilder.puzzleScreen(
    onBack: () -> Unit,
    onOpenPuzzle: (String) -> Unit = {},
    hooks: @Composable () -> PuzzleHooks = { PuzzleHooks() },
) {
    composable<PuzzleRoute> {
        PuzzleRoute(onBack = onBack, onOpenPuzzle = onOpenPuzzle, hooks = hooks())
    }
}
