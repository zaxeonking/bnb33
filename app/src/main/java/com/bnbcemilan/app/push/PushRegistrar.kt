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
        if (!PushConfig.enabled) return
        try {
            if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context, PushConfig.options())
        } catch (e: Exception) {
            // Konfigurasi salah: FCM tidak jalan, app tetap normal.
        }
    }

    private fun ready(): Boolean =
        PushConfig.enabled && try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (e: Exception) {
            false
        }

    suspend fun sync(force: Boolean = false) {
        if (!ready()) return
        try {
            val ids = OrderRules.active(orderStore.snapshot(), System.currentTimeMillis())
                .take(MAX_IDS)
                .map { it.id }
                .sorted()
            val previous = prefStore.pushSignature()
            // Belum pernah mendaftar dan tidak ada pesanan aktif: tidak ada yang perlu dikirim.
            if (ids.isEmpty() && previous.isEmpty()) return
            val token = fetchToken() ?: return
            val signature = token + "|" + ids.joinToString(",")
            if (!force && signature == previous) return
            api.postPushSubscribe(token, ids)
            // Daftar kosong = server menghapus token; tanda dikosongkan agar tidak dikirim berulang.
            prefStore.setPushSignature(if (ids.isEmpty()) "" else signature)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Gagal (offline dll): tanda tidak disimpan, dicoba lagi pada sinkron berikutnya.
        }
    }

    private suspend fun fetchToken(): String? = suspendCancellableCoroutine { cont ->
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (cont.isActive) cont.resume(if (task.isSuccessful) task.result?.takeIf { it.isNotBlank() } else null)
            }
        } catch (e: Exception) {
            if (cont.isActive) cont.resume(null)
        }
    }

    private companion object {
        const val MAX_IDS = 20
    }
}
