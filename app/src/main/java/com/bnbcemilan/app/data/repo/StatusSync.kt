package com.bnbcemilan.app.data.repo

import com.bnbcemilan.app.data.api.ApiErrors
import com.bnbcemilan.app.data.api.ApiException
import com.bnbcemilan.app.data.api.SupabaseRest
import com.bnbcemilan.app.data.store.NotifStore
import com.bnbcemilan.app.data.store.OrderRules
import com.bnbcemilan.app.data.store.OrderStore
import com.bnbcemilan.app.data.store.StoredOrder
import com.bnbcemilan.app.domain.Stage
import com.bnbcemilan.app.domain.StageRules
import com.bnbcemilan.app.notify.SystemNotifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex

/** Hasil pembatalan: [message] siap tampil sebagai toast. */
data class CancelOutcome(val ok: Boolean, val message: String)

sealed interface SyncResult {
    /** Dilewati: sinkron lain sedang berjalan atau baru saja dimulai. */
    data object Skipped : SyncResult

    /** Tidak ada pesanan aktif atau tidak ada perubahan. */
    data object Idle : SyncResult

    data class Updated(val notifications: Int) : SyncResult

    /** [message] siap tampil. */
    data class Failed(val message: String) : SyncResult
}

/**
 * Sinkron status pesanan aktif lewat RPC `get_orders_status` (maks 20 id), memperbarui tahap,
 * membuat notifikasi (anti-duplikat) + notifikasi sistem, dan memuat ulang katalog bila ada yang selesai.
 * Hanya satu sinkron berjalan pada satu waktu.
 */
class StatusSync(
    private val supabase: SupabaseRest,
    private val orderStore: OrderStore,
    private val notifStore: NotifStore,
    private val catalogRepo: CatalogRepo,
    private val notifier: SystemNotifier,
    private val ratingReminder: com.bnbcemilan.app.push.RatingReminder? = null,
) {
    private val mutex = Mutex()
    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    @Volatile
    private var lastStartMs = 0L

    /** [minGapMs] > 0: lewati bila sinkron terakhir dimulai kurang dari itu (meredam pemicu beruntun). */
    suspend fun sync(minGapMs: Long = 0L): SyncResult {
        val now = System.currentTimeMillis()
        if (minGapMs > 0L && now - lastStartMs < minGapMs) return SyncResult.Skipped
        if (!mutex.tryLock()) return SyncResult.Skipped
        try {
            lastStartMs = now
            _syncing.value = true
            return runSync(now)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return SyncResult.Failed((e as? ApiException)?.userMessage ?: ApiErrors.MSG_NETWORK)
        } finally {
            _syncing.value = false
            mutex.unlock()
        }
    }

    /**
     * Batalkan pesanan lewat RPC `cancel_order`. Aturan (masih Baru, < 3 jam) dijaga database.
     * Mengembalikan pesan siap tampil; [ok] true bila benar-benar dibatalkan. Hasil ditolak -> sinkron status terbaru.
     */
    suspend fun cancel(orderId: String): CancelOutcome {
        val code = try {
            supabase.cancelOrder(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return CancelOutcome(false, StageRules.MSG_CANCEL_OFFLINE)
        }
        if (code == "ok") {
            var payment: String? = null
            orderStore.update { cur ->
                cur.map {
                    if (it.id == orderId) {
                        payment = it.payment
                        it.copy(status = "Dibatalkan", stage = Stage.CANCELLED)
                    } else {
                        it
                    }
                }
            }
            // v28: baca status refund dari server (kolom refund_status); hasilnya tidak menentukan pesan pembatalan.
            if (payment != "Cash") {   // QRIS atau metode bayar tak tercatat: server yang menentukan ada-tidaknya refund
                try {
                    sync()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // diam
                }
            }
            return CancelOutcome(true, StageRules.cancelSuccessMessage(payment))
        }
        // Server menolak (mis. sudah diproses/selesai): ambil status terbaru agar kartu ikut benar.
        try {
            sync()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // diam
        }
        return CancelOutcome(false, StageRules.cancelFailureMessage(code))
    }

    /** Setelah pesanan dibuat: catat notifikasi awal (hanya di dalam app), lalu sinkron. */
    suspend fun onOrderPlaced(order: StoredOrder) {
        StatusLogic.initialNotif(order, System.currentTimeMillis())?.let { notifStore.pushIfNew(it) }
        sync()
    }

    private suspend fun runSync(now: Long): SyncResult {
        val orders = orderStore.snapshot()
        val active = OrderRules.watched(orders, now).take(SupabaseRest.MAX_IDS)
        if (active.isEmpty()) return SyncResult.Idle

        val rows = supabase.getOrdersStatus(active.map { it.id })
        val notifs = notifStore.snapshot()
        val plan = StatusLogic.apply(orders, rows, notifs, now)
        if (plan.orders == orders && plan.notifs.isEmpty()) return SyncResult.Idle

        // Notifikasi dulu, baru tahap pesanan disimpan: bila terhenti di tengah, sinkron berikutnya
        // membuat ulang notifikasi yang sama dan anti-duplikat mencegah notifikasi ganda.
        for (n in plan.notifs) {
            if (notifStore.pushIfNew(n)) notifier.show(n)
        }
        orderStore.update { cur -> StatusLogic.apply(cur, rows, notifs, now).orders }
        if (plan.newlyCompleted) {
            ratingReminder?.scheduleAll(orderStore.snapshot())   // pengingat menilai 24 jam setelah selesai
            catalogRepo.refresh()
        }
        return SyncResult.Updated(plan.notifs.size)
    }
}
