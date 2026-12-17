package com.emd.crossworddaily.feature.home

import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
object TodayRoute

@Serializable
object OnboardingRoute

fun NavGraphBuilder.todayScreen(
    onPuzzleClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    bannerAd: @Composable () -> Unit = {},
) {
    composable<TodayRoute> {
        TodayRoute(onPuzzleClick = onPuzzleClick, onCategoryClick = onCategoryClick, bannerAd = bannerAd)
    }
}

fun NavGraphBuilder.onboardingScreen(onFinished: () -> Unit) {
    composable<OnboardingRoute> {
        OnboardingRoute(onFinished = onFinished)
    }
}
