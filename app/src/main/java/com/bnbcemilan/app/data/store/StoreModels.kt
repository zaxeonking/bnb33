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
)

/** Notifikasi dalam app (maks 50, terbaru di depan, id = "<orderId>:<stage>"). */
@Serializable
data class StoredNotif(
    val id: String,
    val orderId: String,
    val stage: String,
    val title: String,
    val body: String,
    val name: String = "",
    val ts: Long = 0L,
    val read: Boolean = false,
)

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
}
