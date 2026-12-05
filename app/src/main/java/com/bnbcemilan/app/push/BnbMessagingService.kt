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
        PushDiag.put(this, PushDiag.TOKEN, "token baru dari FCM (${token.take(10)}...)")
        PushDiag.put(this, PushDiag.TOKEN_FULL, token)
        val container = (application as BnbApp).container
        container.appScope.launch { container.pushRegistrar.sync(force = true) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val container = (application as BnbApp).container
        val broadcast = BroadcastPayload.parse(message.data, message.notification?.title, message.notification?.body)
        if (broadcast != null) {
            PushDiag.put(this, PushDiag.RECEIVED, "pengumuman diterima, kind=${broadcast.kind}")
            try {
                runBlocking { container.pushHandler.handleBroadcast(broadcast) }
            } catch (e: Exception) {
                // Kotak masuk server mengambilnya pada sinkron berikutnya.
            }
            return
        }
        val payload = PushPayload.parse(message.data)
        PushDiag.put(
            this, PushDiag.RECEIVED,
            "diterima, data=${message.data.keys.sorted()}, blokNotification=${message.notification != null}, " +
                "payload=" + if (payload != null) "valid" else "TIDAK VALID (dibuang)",
        )
        if (payload == null) return
        try {
            runBlocking { container.pushHandler.handle(payload) }
        } catch (e: Exception) {
            // Jangan sampai crash: status tetap tersinkron oleh StatusSync/StatusWorker.
        }
    }
}
