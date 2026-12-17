// Advertising: AdMob banners, an occasional interstitial and rewarded ads for hints, plus
// Google's consent (UMP) flow. Ad unit IDs default to Google's public *test* IDs; set the
// crossword.admob.* Gradle properties for release builds (see docs/release-checklist.md).
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

fun adUnit(name: String, testId: String) =
    "\"" + providers.gradleProperty("crossword.admob.$name").getOrElse("").ifBlank { testId } + "\""

android {
    namespace = "com.emd.crossworddaily.core.ads"
    defaultConfig {
        buildConfigField("String", "BANNER_AD_UNIT", adUnit("banner", "ca-app-pub-3940256099942544/9214589741"))
        buildConfigField("String", "INTERSTITIAL_AD_UNIT", adUnit("interstitial", "ca-app-pub-3940256099942544/1033173712"))
        buildConfigField("String", "REWARDED_AD_UNIT", adUnit("rewarded", "ca-app-pub-3940256099942544/5224354917"))
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:ui"))
    api(libs.play.services.ads)
    implementation(libs.user.messaging.platform)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
