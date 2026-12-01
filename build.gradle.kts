// Paksa R8 ke versi yang paham metadata Kotlin 2.3 (AGP 8.13.0 membawa R8 yang lebih lama).
// Lihat tabel: developer.android.com/studio/build/kotlin-d8-r8-versions
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("com.android.tools:r8:8.13.19")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
