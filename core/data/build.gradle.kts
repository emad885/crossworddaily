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
    // Lets Robolectric tests read the generated assets (practice clues).
    testOptions.unitTests.isIncludeAndroidResources = true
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

// The clue bank's general clues, for practice mode (puzzles built on the phone). Pack-only
// clues and anything on the generator's blocklists are left out.
val bundlePracticeClues = tasks.register<BundlePracticeCluesTask>("bundlePracticeClues") {
    val content = rootProject.layout.projectDirectory
    bank.set(content.file("content/clues/bank.jsonl"))
    blocklists.from(
        content.file("tools/generator/data/blocked.txt"),
        content.file("tools/generator/data/blocked-extra.txt"),
    )
    blockedSubstrings.set(content.file("tools/generator/data/blocked-substrings.txt"))
}

extensions.configure<LibraryAndroidComponentsExtension> {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(bundlePuzzles, BundlePuzzlesTask::outputDir)
        variant.sources.assets?.addGeneratedSourceDirectory(bundlePracticeClues, BundlePracticeCluesTask::outputDir)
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

/** Writes practice/clues.jsonl: the bank's general (non-pack) clues, minus blocked answers. */
abstract class BundlePracticeCluesTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val bank: RegularFileProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val blocklists: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val blockedSubstrings: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun bundle() {
        fun words(file: java.io.File) = file.readLines().map { it.trim().uppercase() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        val blocked = blocklists.files.flatMap(::words).toSet()
        val substrings = words(blockedSubstrings.get().asFile)
        val answer = Regex("\"answer\":\\s*\"([A-Z]+)\"")
        val lines = bank.get().asFile.readLines().filter { line ->
            val word = answer.find(line)?.groupValues?.get(1) ?: return@filter false
            "\"category\"" !in line && word !in blocked && substrings.none { it in word }
        }
        val out = outputDir.get().asFile.resolve("practice")
        out.deleteRecursively()
        out.mkdirs()
        out.resolve("clues.jsonl").writeText(lines.joinToString("\n", postfix = "\n"))
    }
}
