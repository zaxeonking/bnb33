package com.bnbcemilan.app.data.api

import okhttp3.OkHttpClient

/**
 * Titik pasang perbaikan TLS untuk Android 6-7 (sertifikat root ISRG X1 belum ada di perangkat lama).
 * SAAT INI NO-OP: aktif hanya bila hasil cek penerbit sertifikat (Fase 0) menunjukkan perlu.
 */
object TlsCompat {
    fun apply(builder: OkHttpClient.Builder): OkHttpClient.Builder = builder
}
