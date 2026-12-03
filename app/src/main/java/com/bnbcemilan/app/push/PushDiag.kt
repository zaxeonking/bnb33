package com.bnbcemilan.app.push

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Catatan diagnosis push di perangkat (SharedPreferences, hanya lokal). Setiap langkah jalur push
 * (init Firebase, ambil token, daftar ke server, terima pesan) menulis hasil terakhirnya di sini,
 * supaya halaman "Cek Notifikasi" bisa menunjukkan langkah mana yang gagal tanpa perlu logcat.
 */
object PushDiag {
    const val INIT = "init"
    const val TOKEN = "token"
    const val SUBSCRIBE = "subscribe"
    const val RECEIVED = "received"
    const val TOKEN_FULL = "token_full"

    private const val FILE = "push_diag"

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private fun stamp(): String = SimpleDateFormat("dd/MM HH:mm:ss", Locale("id", "ID")).format(Date())

    fun put(c: Context, key: String, value: String) {
        try {
            prefs(c).edit().putString(key, value).putString("${key}_at", stamp()).apply()
        } catch (e: Exception) {
            // Diagnosis tidak boleh mengganggu jalur utama.
        }
    }

    fun raw(c: Context, key: String): String? = try {
        prefs(c).getString(key, null)
    } catch (e: Exception) {
        null
    }

    /** "hasil (waktu)" atau null bila belum pernah tercatat. */
    fun display(c: Context, key: String): String? {
        val v = raw(c, key) ?: return null
        val at = raw(c, "${key}_at")
        return if (at != null) "$v ($at)" else v
    }
}
