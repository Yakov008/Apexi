// Android library: bundled content (exercises, templates) and, from step M2, the Room database.
plugins {
    id("com.google.devtools.ksp") version "2.3.12"
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.yakov008.apexi.data"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Content tests read the bundled JSON from disk; declare it so they rerun when content changes.
tasks.withType<Test>().configureEach {
    inputs.dir("src/main/assets").withPropertyName("bundledContent")
}

dependencies {
    api("androidx.room:room-runtime:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    api(project(":domain"))
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.junit)
}
