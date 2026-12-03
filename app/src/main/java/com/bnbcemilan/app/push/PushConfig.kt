package com.bnbcemilan.app.push

import com.bnbcemilan.app.BuildConfig
import com.google.firebase.FirebaseOptions

/**
 * Konfigurasi Firebase dari BuildConfig (diisi build.gradle.kts dari secret FIREBASE_*), bukan dari
 * google-services.json. Bila salah satu kosong, FCM nonaktif dan seluruh jalur push dilewati.
 */
object PushConfig {
    // Bentuk yang diminta Firebase SDK: API key = 39 karakter berawalan "A" (umumnya "AIza..."); App ID = 1:<angka>:android:<hex>.
    private val apiKeyRe = Regex("^A[\\w-]{38}$")
    private val appIdRe = Regex("^1:\\d+:android:[0-9a-fA-F]+$")
    private val senderIdRe = Regex("^\\d+$")

    /** Daftar masalah konfigurasi (kosong = semua nilai terlihat benar). Tidak pernah memuat nilai lengkap, hanya panjang/awalan. */
    fun problems(): List<String> = buildList {
        val key = BuildConfig.FIREBASE_API_KEY
        if (key.isBlank()) add("FIREBASE_API_KEY kosong")
        else if (!apiKeyRe.matches(key)) {
            add("FIREBASE_API_KEY bukan API key valid: ${key.length} karakter, awalan \"${key.take(4)}\" (seharusnya 39 karakter, awalan \"AIza\", nilai 'current_key' di google-services.json)")
        }
        val appId = BuildConfig.FIREBASE_APP_ID
        if (appId.isBlank()) add("FIREBASE_APP_ID kosong")
        else if (!appIdRe.matches(appId)) add("FIREBASE_APP_ID formatnya salah (seharusnya 1:<angka>:android:<hex>, nilai 'mobilesdk_app_id')")
        if (BuildConfig.FIREBASE_PROJECT_ID.isBlank()) add("FIREBASE_PROJECT_ID kosong")
        val sender = BuildConfig.FIREBASE_SENDER_ID
        if (sender.isBlank()) add("FIREBASE_SENDER_ID kosong")
        else if (!senderIdRe.matches(sender)) add("FIREBASE_SENDER_ID harus angka saja (nilai 'project_number')")
    }

    val enabled: Boolean
        get() = problems().isEmpty()

    fun options(): FirebaseOptions =
        FirebaseOptions.Builder()
            .setApiKey(BuildConfig.FIREBASE_API_KEY)
            .setApplicationId(BuildConfig.FIREBASE_APP_ID)
            .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
            .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
            .build()
}
