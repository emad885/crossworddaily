import com.android.build.api.variant.LibraryAndroidComponentsExtension
import java.security.MessageDigest

// Local data: the Room database (puzzles + progress), DataStore settings, and the
// puzzles bundled into the app from content/puzzles/.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
    alias(libs.plugins.kotlin.serialization) // remote feed manifest
}

android {
    namespace = "com.emd.crossworddaily.core.data"
    // Fakes in src/testFixtures, shared with the feature modules' tests.
    testFixtures.enable = true

    defaultConfig {
        // Where to download new puzzles from. Empty = bundled puzzles only.
        // Set crossword.feedUrl in gradle.properties (or ~/.gradle/gradle.properties).
        val feedUrl = providers.gradleProperty("crossword.feedUrl").getOrElse("")
        buildConfigField("String", "PUZZLE_FEED_URL", "\"$feedUrl\"")
    }
    buildFeatures {
        buildConfig = true
    }

}

room {
    // Room writes a JSON description of each schema version here. It is committed so
    // future migrations can be checked against the exact shape of older databases.
    schemaDirectory("$projectDir/schemas")
}

// Copy the finished puzzles into the app's assets, with a manifest whose version
// changes whenever any puzzle changes. The app re-imports only when that version changes.
val bundlePuzzles = tasks.register<BundlePuzzlesTask>("bundlePuzzles") {
    puzzles.from(fileTree(rootProject.layout.projectDirectory.dir("content/puzzles")) { include("*.json") })
}

extensions.configure<LibraryAndroidComponentsExtension> {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(bundlePuzzles, BundlePuzzlesTask::outputDir)
    }
}

dependencies {
    testFixturesImplementation(libs.kotlinx.coroutines.test)
    testFixturesImplementation(libs.junit)
    api(project(":core:puzzle"))

    implementation(libs.room.runtime)
    ksp(libs.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)
    annotationProcessor(libs.kotlin.metadata.jvm) // used by Hilt's final aggregation step
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(testFixtures(project(":core:puzzle")))
    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
}

/** Writes puzzles/<id>.json plus puzzles/manifest.txt (first line: content version). */
abstract class BundlePuzzlesTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val puzzles: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun bundle() {
        val out = outputDir.get().asFile.resolve("puzzles")
        out.deleteRecursively()
        out.mkdirs()
        val files = puzzles.files.sortedBy { it.name }
        val digest = MessageDigest.getInstance("SHA-256")
        files.forEach { file ->
            digest.update(file.name.toByteArray())
            digest.update(file.readBytes())
            file.copyTo(out.resolve(file.name))
        }
        val version = digest.digest().joinToString("") { byte -> "%02x".format(byte) }.take(16)
        out.resolve("manifest.txt").writeText(
            (listOf(version) + files.map { it.name }).joinToString("\n", postfix = "\n"),
        )
    }
}
