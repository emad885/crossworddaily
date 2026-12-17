// Google Play Billing: the one-time "remove_ads" purchase that unlocks Premium.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.emd.crossworddaily.core.billing"
}

dependencies {
    implementation(project(":core:data"))
    implementation(libs.billing)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
