package com.bnbcemilan.app.push

import com.bnbcemilan.app.BuildConfig
import com.google.firebase.FirebaseOptions

/**
 * Konfigurasi Firebase dari BuildConfig (diisi build.gradle.kts dari secret FIREBASE_*), bukan dari
 * google-services.json. Bila salah satu kosong, FCM nonaktif dan seluruh jalur push dilewati.
 */
object PushConfig {
    val enabled: Boolean
        get() = BuildConfig.FIREBASE_API_KEY.isNotBlank() &&
            BuildConfig.FIREBASE_APP_ID.isNotBlank() &&
            BuildConfig.FIREBASE_PROJECT_ID.isNotBlank() &&
            BuildConfig.FIREBASE_SENDER_ID.isNotBlank()

    fun options(): FirebaseOptions =
        FirebaseOptions.Builder()
            .setApiKey(BuildConfig.FIREBASE_API_KEY)
            .setApplicationId(BuildConfig.FIREBASE_APP_ID)
            .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
            .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
            .build()
}
