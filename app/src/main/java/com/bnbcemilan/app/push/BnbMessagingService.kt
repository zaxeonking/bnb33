package com.bnbcemilan.app.push

import com.bnbcemilan.app.BnbApp
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Menerima pesan data dari api/push-send (prioritas tinggi), bahkan saat app ditutup (selama tidak
 * di-"Force stop" pengguna). onMessageReceived berjalan di thread latar milik FCM, jadi runBlocking
 * aman; kerjanya hanya baca/tulis penyimpanan lokal + tampilkan notifikasi (tanpa jaringan).
 */
class BnbMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        val container = (application as BnbApp).container
        container.appScope.launch { container.pushRegistrar.sync(force = true) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val payload = PushPayload.parse(message.data) ?: return
        val container = (application as BnbApp).container
        try {
            runBlocking { container.pushHandler.handle(payload) }
        } catch (e: Exception) {
            // Jangan sampai crash: status tetap tersinkron oleh StatusSync/StatusWorker.
        }
    }
}
