package com.emd.crossworddaily.feature.archive

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
object ArchiveRoute

@Serializable
data class CategoryRoute(val categoryId: String)

fun NavController.navigateToCategory(categoryId: String) = navigate(CategoryRoute(categoryId))

fun NavGraphBuilder.archiveScreens(
    onPuzzleClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onBack: () -> Unit,
    bannerAd: @Composable () -> Unit = {},
) {
    composable<ArchiveRoute> {
        ArchiveRoute(onPuzzleClick = onPuzzleClick, onCategoryClick = onCategoryClick, bannerAd = bannerAd)
    }
    composable<CategoryRoute> {
        CategoryRoute(onPuzzleClick = onPuzzleClick, onBack = onBack)
    }
}
