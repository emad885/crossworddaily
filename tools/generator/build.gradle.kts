import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Offline command-line puzzle generator. Never shipped in the app.
// Run with: ./gradlew :tools:generator:run --args="<command> [options]"
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

application {
    mainClass.set("com.emd.crossworddaily.generator.MainKt")
}

// Run from the repository root so paths like content/drafts work as written.
tasks.named<JavaExec>("run") {
    workingDir = rootDir
}

dependencies {
    implementation(project(":core:puzzle"))
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
