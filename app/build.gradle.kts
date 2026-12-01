import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Diteruskan workflow: -PAPI_BASE_URL=... dan -PVERSION_CODE=...
val apiBaseUrl: String = (findProperty("API_BASE_URL") as String?)
    ?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() }
    ?: "https://bnb33.vercel.app"
val appVersionCode: Int = (findProperty("VERSION_CODE") as String?)?.toIntOrNull() ?: 1

// ---- Penandatanganan APK release ----
// Kredensial dibaca dari -P... atau variabel lingkungan (diisi workflow dari GitHub Secrets).
// Bila tidak lengkap, build release tetap jalan dan ditandatangani kunci debug (untuk uji saja).
fun signingValue(name: String): String? =
    (findProperty(name) as String?)?.takeIf { it.isNotBlank() }
        ?: System.getenv(name)?.takeIf { it.isNotBlank() }

val releaseKeystore = signingValue("KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
val releaseStorePassword = signingValue("KEYSTORE_PASSWORD")
val releaseKeyAlias = signingValue("KEY_ALIAS")
val releaseKeyPassword = signingValue("KEY_PASSWORD") ?: releaseStorePassword
val hasReleaseSigning = releaseKeystore != null && releaseStorePassword != null && releaseKeyAlias != null

android {
    namespace = "com.bnbcemilan.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.bnbcemilan.app"
        minSdk = 23
        targetSdk = 36
        versionCode = appVersionCode
        versionName = "0.7.0"
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // R8: buang kode library yang tidak terpakai + persingkat, dan buang resource tak terpakai.
            // Ini yang mengecilkan APK dari ±11 MB (dex mentah ±28 MB) ke beberapa MB.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)
    implementation(libs.androidx.datastore.preferences)
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
}
