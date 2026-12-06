package com.bnbcemilan.app.push

import com.bnbcemilan.app.data.store.NotifStore
import com.bnbcemilan.app.data.store.OrderStore
import com.bnbcemilan.app.data.store.StoredNotif
import com.bnbcemilan.app.notify.SystemNotifier

/**
 * Menerapkan satu pesan push ke penyimpanan lokal + menampilkan notifikasi sistem.
 * Tidak memakai jaringan (cepat, aman dijalankan di service FCM); status resmi tetap
 * disinkronkan StatusSync saat app dibuka dan oleh StatusWorker.
 */
class PushHandler(
    private val orderStore: OrderStore,
    private val notifStore: NotifStore,
    private val notifier: SystemNotifier,
    private val ratingReminder: RatingReminder? = null,
) {
    /** Simpan pengumuman ke daftar notifikasi (id "bc:<uuid>", sama dengan kotak masuk server => tidak dobel). */
    suspend fun handleBroadcast(p: BroadcastPayload, nowMs: Long = System.currentTimeMillis()): Boolean =
        notifStore.mergeInbox(
            listOf(StoredNotif(id = "bc:" + p.notificationId, kind = p.kind, title = p.title, body = p.body, ts = nowMs)),
        ).added > 0

    /** Banyak notifikasi baru yang dibuat (0 bila diabaikan/duplikat). */
    suspend fun handle(p: PushPayload, nowMs: Long = System.currentTimeMillis()): Int {
        val notifs = notifStore.snapshot()
        val plan = PushLogic.plan(orderStore.snapshot(), notifs, p, nowMs) ?: return 0
        // Sama dengan StatusSync: notifikasi dulu, baru tahap pesanan disimpan (anti-duplikat melindungi bila terhenti).
        var shown = 0
        for (n in plan.notifs) {
            if (notifStore.pushIfNew(n)) {
                notifier.show(n)
                shown++
            }
        }
        orderStore.update { cur -> PushLogic.plan(cur, notifs, p, nowMs)?.orders ?: cur }
        if (plan.newlyCompleted) ratingReminder?.scheduleAll(orderStore.snapshot())
        return shown
    }
}
