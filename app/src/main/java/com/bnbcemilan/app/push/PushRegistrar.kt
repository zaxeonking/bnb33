package com.bnbcemilan.app.push

import android.content.Context
import com.bnbcemilan.app.data.api.BnbApi
import com.bnbcemilan.app.data.store.OrderRules
import com.bnbcemilan.app.data.store.OrderStore
import com.bnbcemilan.app.data.store.PrefStore
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Menyalakan Firebase secara manual (tanpa google-services.json) dan mendaftarkan token FCM +
 * id pesanan aktif ke server (api/push-subscribe). Server hanya mengirim push untuk id pesanan
 * yang didaftarkan di sini. Pendaftaran diulang hanya bila token atau daftar pesanan aktif berubah.
 */
class PushRegistrar(
    private val context: Context,
    private val api: BnbApi,
    private val orderStore: OrderStore,
    private val prefStore: PrefStore,
) {
    /** Panggil di Application.onCreate, sebelum komponen FCM apa pun menerima pesan. */
    fun initFirebase() {
        if (!PushConfig.enabled) {
            PushDiag.put(context, PushDiag.INIT, "NONAKTIF: " + PushConfig.problems().joinToString("; "))
            return
        }
        try {
            if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context, PushConfig.options())
            PushDiag.put(context, PushDiag.INIT, "OK")
        } catch (e: Exception) {
            // Konfigurasi salah: FCM tidak jalan, app tetap normal.
            PushDiag.put(context, PushDiag.INIT, "GAGAL: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun ready(): Boolean =
        PushConfig.enabled && try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (e: Exception) {
            false
        }

    suspend fun sync(force: Boolean = false) {
        if (!ready()) {
            PushDiag.put(context, PushDiag.SUBSCRIBE, "dilewati: Firebase belum aktif")
            return
        }
        try {
            val ids = OrderRules.watched(orderStore.snapshot(), System.currentTimeMillis())
                .take(MAX_IDS)
                .map { it.id }
                .sorted()
            val previous = prefStore.pushSignature()
            // Belum pernah mendaftar dan tidak ada pesanan aktif: tidak ada yang perlu dikirim.
            if (ids.isEmpty() && previous.isEmpty()) {
                PushDiag.put(context, PushDiag.SUBSCRIBE, "dilewati: belum ada pesanan aktif di HP ini")
                return
            }
            val token = fetchToken() ?: return
            val signature = token + "|" + ids.joinToString(",")
            if (!force && signature == previous) {
                PushDiag.put(context, PushDiag.SUBSCRIBE, "dilewati: sudah terdaftar (${ids.size} pesanan)")
                return
            }
            api.postPushSubscribe(token, ids)
            PushDiag.put(context, PushDiag.SUBSCRIBE, "OK: terdaftar di server (${ids.size} pesanan aktif)")
            // Daftar kosong = server menghapus token; tanda dikosongkan agar tidak dikirim berulang.
            prefStore.setPushSignature(if (ids.isEmpty()) "" else signature)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Gagal (offline dll): tanda tidak disimpan, dicoba lagi pada sinkron berikutnya.
            val msg = e.message.orEmpty()
            val hint = when {
                "404" in msg -> " -> /api/push-subscribe tidak ada di server (zip web belum di-deploy ke Vercel yang dipakai app)"
                "405" in msg -> " -> server menolak metode POST (versi endpoint tidak cocok)"
                "401" in msg || "403" in msg -> " -> server menolak izin akses"
                Regex("\\b5\\d\\d\\b").containsMatchIn(msg) -> " -> error di server (cek Vercel Logs /api/push-subscribe)"
                else -> ""
            }
            PushDiag.put(context, PushDiag.SUBSCRIBE, "GAGAL: $msg$hint")
        }
    }

    private suspend fun fetchToken(): String? = suspendCancellableCoroutine { cont ->
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                val token = if (task.isSuccessful) task.result?.takeIf { it.isNotBlank() } else null
                if (token != null) {
                    PushDiag.put(context, PushDiag.TOKEN, "OK (${token.take(10)}...)")
                    PushDiag.put(context, PushDiag.TOKEN_FULL, token)
                } else {
                    val why = task.exception?.let { "${it.javaClass.simpleName}: ${it.message}" } ?: "token kosong"
                    PushDiag.put(context, PushDiag.TOKEN, "GAGAL ambil token: $why")
                }
                if (cont.isActive) cont.resume(token)
            }
        } catch (e: Exception) {
            PushDiag.put(context, PushDiag.TOKEN, "GAGAL: ${e.javaClass.simpleName}: ${e.message}")
            if (cont.isActive) cont.resume(null)
        }
    }

    private companion object {
        const val MAX_IDS = 20
    }
}
