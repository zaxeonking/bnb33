package com.bnbcemilan.app.data.store

import com.bnbcemilan.app.core.StoreConfig
import com.bnbcemilan.app.domain.Stage
import com.bnbcemilan.app.domain.StageRules
import com.bnbcemilan.app.domain.model.CartEntry
import kotlinx.serialization.Serializable

/** Bentuk setara localStorage web: keranjang hanya {key, productId, optionId, qty}. */
@Serializable
data class StoredCartEntry(
    val key: String,
    val productId: String,
    val optionId: String? = null,
    val qty: Int = 1,
)

fun StoredCartEntry.toDomain() = CartEntry(key, productId, optionId, qty)
fun CartEntry.toStored() = StoredCartEntry(key, productId, optionId, qty)

@Serializable
data class StoredOrderItem(
    val productId: String? = null,
    val name: String = "",
    val variant: String? = null,
    val qty: Int = 1,
)

/** Riwayat pesanan lokal (maks 20, terbaru di depan). */
@Serializable
data class StoredOrder(
    val id: String,
    val name: String = "",
    val pickup: String = "",
    val total: Long = 0L,
    val items: List<StoredOrderItem> = emptyList(),
    val createdAt: Long = 0L,
    val status: String = "Baru",
    val stage: Stage? = null,
    /** "QRIS" / "Cash" (v20). Null = pesanan lama. Dipakai untuk catatan refund pada pesanan QRIS yang dibatalkan. */
    val payment: String? = null,
    /**
     * Status refund dari server (v28). Null = belum diketahui; selain itu "none" (tidak ada dana yang perlu
     * dikembalikan), "Perlu Refund" atau "Sudah Direfund". Lihat [StageRules.REFUND_NONE].
     */
    val refund: String? = null,
    /** Waktu app mengetahui pesanan Selesai (ms). 0 = tidak diketahui (pesanan lama): tanpa pengingat menilai. */
    val completedAt: Long = 0L,
    /** Pengingat menilai sudah dikirim (atau tidak perlu lagi). Hanya sekali per pesanan. */
    val rateReminded: Boolean = false,
)

/**
 * Notifikasi dalam app (maks [StoreConfig.MAX_NOTIFS], terbaru di depan).
 * Status pesanan: id = "<orderId>:<stage>". Pengumuman dari server (v25): id = "bc:<uuid>", [orderId] dan [stage]
 * kosong, [kind] = "broadcast" atau "info".
 */
@Serializable
data class StoredNotif(
    val id: String,
    val orderId: String = "",
    val stage: String = "",
    val title: String,
    val body: String,
    val name: String = "",
    val ts: Long = 0L,
    val read: Boolean = false,
    val kind: String = "",
) {
    /** Pengumuman umum (bukan status pesanan): tidak membuka tab Pesanan saat diketuk. */
    val isAnnouncement: Boolean get() = orderId.isBlank()
}

/** Ringkasan hasil [NotifRules.mergeInbox]. */
data class InboxMerge(val list: List<StoredNotif>, val added: Int, val fresh: Int, val freshTitle: String)

/** Aturan murni untuk daftar pesanan lokal. */
object OrderRules {
    /** Pesanan baru di depan, status awal "Baru"/PENDING, id sama diganti, maks [StoreConfig.MAX_ORDERS]. */
    fun add(list: List<StoredOrder>, order: StoredOrder): List<StoredOrder> =
        (listOf(order.copy(status = "Baru", stage = Stage.PENDING)) + list.filter { it.id != order.id })
            .take(StoreConfig.MAX_ORDERS)

    fun replace(list: List<StoredOrder>, updated: StoredOrder): List<StoredOrder> =
        list.map { if (it.id == updated.id) updated else it }

    /** Pesanan aktif = belum selesai dan umur < 2 hari: hanya ini yang dipantau. */
    fun active(list: List<StoredOrder>, nowMs: Long): List<StoredOrder> =
        list.filter { StageRules.isActive(it.stage, it.createdAt, nowMs) }

    /** Dipantau sinkron: pesanan aktif + pesanan QRIS dibatalkan yang refund-nya belum selesai (maks. 30 hari, v28). */
    fun watched(list: List<StoredOrder>, nowMs: Long): List<StoredOrder> =
        list.filter {
            StageRules.isActive(it.stage, it.createdAt, nowMs) ||
                StageRules.awaitingRefund(it.stage, it.payment, it.refund, it.createdAt, nowMs)
        }
}

/** Aturan murni untuk daftar notifikasi lokal. */
object NotifRules {
    /** Satu notifikasi per (pesanan, tahap): id yang sudah ada diabaikan. Maks [StoreConfig.MAX_NOTIFS]. */
    fun push(list: List<StoredNotif>, notif: StoredNotif): List<StoredNotif> =
        if (list.any { it.id == notif.id }) list
        else (listOf(notif) + list).take(StoreConfig.MAX_NOTIFS)

    fun markRead(list: List<StoredNotif>, id: String): List<StoredNotif> =
        list.map { if (it.id == id) it.copy(read = true) else it }

    fun markAllRead(list: List<StoredNotif>): List<StoredNotif> =
        list.map { if (it.read) it else it.copy(read = true) }

    fun unreadCount(list: List<StoredNotif>): Int = list.count { !it.read }

    /**
     * Gabungkan notifikasi dari server (port `syncInbox`, js/live.js v25). Dilewati bila id sudah ada, sudah
     * pernah dihapus pengguna ([dismissed]), atau lebih tua dari yang sudah terpangkas (daftar penuh).
     * Yang berstempel waktu <= [since] (sebelum app pertama dibuka di perangkat ini) masuk sebagai riwayat
     * (sudah dibaca); sisanya belum dibaca. Hasil terbaru di depan, maks [StoreConfig.MAX_NOTIFS].
     */
    fun mergeInbox(
        list: List<StoredNotif>,
        incoming: List<StoredNotif>,
        since: Long,
        dismissed: Set<String> = emptySet(),
    ): InboxMerge {
        val have = list.mapTo(HashSet()) { it.id }
        val floor = if (list.size >= StoreConfig.MAX_NOTIFS) list.minOf { it.ts } else 0L
        val merged = list.toMutableList()
        var added = 0
        var fresh = 0
        var freshTitle = ""
        for (n in incoming) {
            if (n.id.isBlank() || n.id in have || n.id in dismissed || n.ts < floor) continue
            have += n.id
            val read = n.ts <= since
            merged += n.copy(read = read)
            added++
            if (!read) {
                fresh++
                if (freshTitle.isEmpty()) freshTitle = n.title
            }
        }
        if (added == 0) return InboxMerge(list, 0, 0, "")
        val sorted = merged.sortedByDescending { it.ts }   // sortedBy stabil: urutan sisip tetap untuk waktu yang sama
        return InboxMerge(sorted.take(StoreConfig.MAX_NOTIFS), added, fresh, freshTitle)
    }
}
