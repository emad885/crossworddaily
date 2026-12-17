// Shared look and feel: the app theme and icons used by every screen.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.emd.crossworddaily.core.ui"
    buildFeatures {
        compose = true
    }
}

dependencies {
    api(project(":core:data")) // UI components display data models such as PuzzleSummary
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.ui.tooling.preview)
    debugApi(libs.androidx.compose.ui.tooling)
}
