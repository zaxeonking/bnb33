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
// "pemilik/repo" GitHub tempat APK dirilis (untuk cek update). Di GitHub Actions terisi otomatis dari GITHUB_REPOSITORY.
val githubRepo: String = ((findProperty("GITHUB_REPO") as String?) ?: System.getenv("GITHUB_REPOSITORY") ?: "")
    .replace("\"", "").trim()

// ---- Penandatanganan APK release ----
// Kredensial dibaca dari -P... atau variabel lingkungan (diisi workflow dari GitHub Secrets).
// Bila tidak lengkap, build release tetap jalan dan ditandatangani kunci debug (untuk uji saja).
fun envValue(name: String): String? =
    (findProperty(name) as String?)?.takeIf { it.isNotBlank() }
        ?: System.getenv(name)?.takeIf { it.isNotBlank() }

val releaseKeystore = envValue("KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
val releaseStorePassword = envValue("KEYSTORE_PASSWORD")
val releaseKeyAlias = envValue("KEY_ALIAS")
val releaseKeyPassword = envValue("KEY_PASSWORD") ?: releaseStorePassword
val hasReleaseSigning = releaseKeystore != null && releaseStorePassword != null && releaseKeyAlias != null

// ---- Konfigurasi Firebase (FCM) ----
// Tanpa plugin google-services (tak perlu google-services.json di repo): empat nilai ini dibaca dari
// -P... atau variabel lingkungan (GitHub Secrets). Bila ada yang kosong, FCM nonaktif dan app tetap
// jalan (notifikasi latar tetap lewat WorkManager). Nilainya ada di google-services.json dari Firebase Console.
fun fbValue(name: String): String = (envValue(name) ?: "").replace("\"", "").trim()
val fbApiKey = fbValue("FIREBASE_API_KEY")
val fbAppId = fbValue("FIREBASE_APP_ID")
val fbProjectId = fbValue("FIREBASE_PROJECT_ID")
val fbSenderId = fbValue("FIREBASE_SENDER_ID")

android {
    // MainActivity memakai ComponentActivity (bukan FragmentActivity), jadi peringatan versi Fragment ini
    // salah sasaran; tanpa ini lintVitalRelease menggagalkan build release.
    lint {
        disable += "InvalidFragmentVersionForActivityResult"
    }
    namespace = "com.bnbcemilan.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.bnbcemilan.app"
        minSdk = 23
        targetSdk = 36
        versionCode = appVersionCode
        versionName = "1.0.0"
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        buildConfigField("String", "GITHUB_REPO", "\"$githubRepo\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"$fbApiKey\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"$fbAppId\"")
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"$fbProjectId\"")
        buildConfigField("String", "FIREBASE_SENDER_ID", "\"$fbSenderId\"")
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
    implementation(libs.androidx.work.runtime.ktx)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
}
