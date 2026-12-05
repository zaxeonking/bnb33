package com.bnbcemilan.app.data.repo

import com.bnbcemilan.app.data.api.BnbApi
import com.bnbcemilan.app.data.api.InboxResponse
import com.bnbcemilan.app.data.store.NotifStore
import com.bnbcemilan.app.data.store.OrderStore
import com.bnbcemilan.app.data.store.StoredNotif
import com.bnbcemilan.app.data.store.StoredOrder
import java.time.OffsetDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex

/** Pemetaan murni respons `/api/notifications` -> [StoredNotif] (port `syncInbox`, js/live.js v25). */
object InboxLogic {
    const val MAX_TITLE = 80
    const val MAX_BODY = 300

    /** ISO-8601 dari Postgres ("2026-12-05T10:00:00.123456+00:00") -> ms; gagal -> [fallbackMs]. */
    fun parseTs(text: String?, fallbackMs: Long): Long =
        try {
            if (text.isNullOrBlank()) fallbackMs else OffsetDateTime.parse(text).toInstant().toEpochMilli()
        } catch (e: Exception) {
            fallbackMs
        }

    fun toNotifs(resp: InboxResponse, orders: List<StoredOrder>, nowMs: Long): List<StoredNotif> {
        val out = mutableListOf<StoredNotif>()
        for (item in resp.items) {
            out += StoredNotif(
                id = "bc:" + item.id,
                kind = item.kind,
                title = item.title.take(MAX_TITLE),
                body = item.body.take(MAX_BODY),
                ts = parseTs(item.createdAt, nowMs),
            )
        }
        for (item in resp.orders) {
            val oid = item.orderId.trim().lowercase()
            val order = orders.firstOrNull { o -> o.id.lowercase() == oid }
            out += StoredNotif(
                id = "$oid:${item.stage}",
                orderId = oid,
                stage = item.stage,
                title = item.title.take(MAX_TITLE),
                body = item.body.take(MAX_BODY),
                name = order?.name.orEmpty(),
                ts = parseTs(item.createdAt, nowMs),
            )
        }
        return out
    }
}

/**
 * Mengambil kotak masuk notifikasi dari server (pengumuman, info, status pesanan yang dipush saat app tertutup)
 * dan menyimpannya di [NotifStore]. Gagal apa pun = diam; dicoba lagi pada pemicu berikutnya.
 */
class InboxSync(
    private val api: BnbApi,
    private val orderStore: OrderStore,
    private val notifStore: NotifStore,
) {
    private val mutex = Mutex()

    @Volatile
    private var lastStartMs = 0L

    private val _fresh = MutableSharedFlow<String>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** Judul notifikasi baru (belum dibaca) yang baru masuk; AppRoot menampilkannya sebagai toast. */
    val fresh: SharedFlow<String> = _fresh.asSharedFlow()

    /** [minGapMs] > 0: lewati bila sinkron terakhir dimulai kurang dari itu. */
    suspend fun sync(minGapMs: Long = 0L) {
        val now = System.currentTimeMillis()
        if (minGapMs > 0L && now - lastStartMs < minGapMs) return
        if (!mutex.tryLock()) return
        try {
            lastStartMs = now
            val orders = orderStore.snapshot()
            val resp = api.getNotifications(orders.map { it.id })
            val merge = notifStore.mergeInbox(InboxLogic.toNotifs(resp, orders, now))
            if (merge.fresh > 0) _fresh.tryEmit(merge.freshTitle)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // jaringan putus / server belum siap: diam
        } finally {
            mutex.unlock()
        }
    }
}
