import java.util.Properties

// Android app module. AGP 9 compiles Kotlin itself ("built-in Kotlin"), so there is no
// kotlin-android plugin: just Compose, plus KSP and Hilt for dependency injection.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization) // type-safe navigation routes
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.emd.crossworddaily"
    defaultConfig {
        applicationId = "com.emd.crossworddaily"
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        // AdMob app ID (Google's public test ID unless crossword.admob.appId is set) and the
        // privacy policy link shown in Settings. See docs/release-checklist.md.
        manifestPlaceholders["admobAppId"] = providers.gradleProperty("crossword.admob.appId").getOrElse("")
            .ifBlank { "ca-app-pub-3940256099942544~3347511713" }
        val privacyUrl = providers.gradleProperty("crossword.privacyPolicyUrl").getOrElse("")
        buildConfigField("String", "PRIVACY_POLICY_URL", "\"$privacyUrl\"")
    }

    // Release signing: reads keystore.properties (never committed) if it exists. Without it,
    // release builds are unsigned (fine for CI checks; Play needs a signed bundle).
    // See docs/release-checklist.md for creating the upload key.
    val keystoreFile = rootProject.file("keystore.properties")
    val releaseSigning = if (keystoreFile.exists()) {
        val props = Properties().apply { keystoreFile.inputStream().use { load(it) } }
        signingConfigs.create("release") {
            storeFile = rootProject.file(props.getProperty("storeFile"))
            storePassword = props.getProperty("storePassword")
            keyAlias = props.getProperty("keyAlias")
            keyPassword = props.getProperty("keyPassword")
        }
    } else {
        null
    }

    buildTypes {
        release {
            signingConfig = releaseSigning
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:puzzle"))
    implementation(project(":core:data"))
    implementation(project(":core:ui"))
    implementation(project(":core:sync"))
    implementation(project(":core:ads"))
    implementation(project(":core:billing"))
    implementation(project(":feature:puzzle"))
    implementation(project(":feature:home"))
    implementation(project(":feature:archive"))
    implementation(project(":feature:stats"))
    implementation(project(":feature:settings"))
    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)
    annotationProcessor(libs.kotlin.metadata.jvm) // used by Hilt's final aggregation step
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    ksp(libs.androidx.hilt.compiler) // @HiltWorker

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
