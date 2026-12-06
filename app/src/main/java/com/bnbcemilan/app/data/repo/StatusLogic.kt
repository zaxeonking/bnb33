package com.bnbcemilan.app.data.repo

import com.bnbcemilan.app.data.api.OrderStatusRow
import com.bnbcemilan.app.data.store.StoredNotif
import com.bnbcemilan.app.data.store.StoredOrder
import com.bnbcemilan.app.domain.Stage
import com.bnbcemilan.app.domain.StageRules

/** Hasil rencana sinkron: pesanan terbaru, notifikasi yang perlu dibuat, dan apakah ada pesanan baru selesai. */
data class StatusPlan(
    val orders: List<StoredOrder>,
    val notifs: List<StoredNotif>,
    val newlyCompleted: Boolean,
)

/** Port `applyStatus` (js/live.js): murni, tanpa jaringan/penyimpanan. */
object StatusLogic {
    fun notifId(orderId: String, stage: Stage): String = "$orderId:${stage.name}"

    fun notifFor(order: StoredOrder, stage: Stage, pickup: String?, nowMs: Long): StoredNotif? {
        val copy = StageRules.copyFor(stage, pickup, order.payment) ?: return null
        return StoredNotif(
            id = notifId(order.id, stage),
            orderId = order.id,
            stage = stage.name,
            title = copy.title,
            body = copy.body,
            name = order.name,
            ts = nowMs,
            read = false,
        )
    }

    /** Notifikasi "Refund Selesai" (v28+); id sama dengan kotak masuk server dan push, jadi tidak dobel. */
    fun refundNotif(order: StoredOrder, nowMs: Long): StoredNotif = StoredNotif(
        id = notifId(order.id, StageRules.REFUND_STAGE),
        orderId = order.id,
        stage = StageRules.REFUND_STAGE,
        title = StageRules.REFUND_DONE_COPY.title,
        body = StageRules.REFUND_DONE_COPY.body,
        name = order.name,
        ts = nowMs,
        read = false,
    )

    /** Notifikasi "Pembayaran Ditolak" (hanya lewat push/kotak masuk server; id sama, jadi tidak dobel). */
    fun paymentRejectedNotif(order: StoredOrder, nowMs: Long): StoredNotif = StoredNotif(
        id = notifId(order.id, StageRules.PAYMENT_REJECTED_STAGE),
        orderId = order.id,
        stage = StageRules.PAYMENT_REJECTED_STAGE,
        title = StageRules.PAYMENT_REJECTED_COPY.title,
        body = StageRules.PAYMENT_REJECTED_COPY.body,
        name = order.name,
        ts = nowMs,
        read = false,
    )

    /** Pengingat menilai (sekali per pesanan). */
    fun rateReminderNotif(order: StoredOrder, nowMs: Long): StoredNotif {
        val copy = StageRules.rateReminderCopy(StageRules.shortId(order.id))
        return StoredNotif(
            id = notifId(order.id, StageRules.RATE_REMINDER_STAGE),
            orderId = order.id,
            stage = StageRules.RATE_REMINDER_STAGE,
            title = copy.title,
            body = copy.body,
            name = order.name,
            ts = nowMs,
            read = false,
        )
    }

    fun notifId(orderId: String, stage: String): String = "$orderId:$stage"

    /** Notifikasi awal \"Menunggu Konfirmasi\" saat pesanan berhasil dibuat. */
    fun initialNotif(order: StoredOrder, nowMs: Long): StoredNotif? =
        notifFor(order, Stage.PENDING, order.pickup, nowMs)

    /**
     * Terapkan baris status dari server. Notifikasi dibuat hanya bila TAHAP BERUBAH dan belum ada
     * notifikasi dengan id yang sama (anti-duplikat per pesanan+tahap). Status tak dikenal -> tahap null,
     * tanpa notifikasi, teks status asli disimpan.
     */
    fun apply(
        orders: List<StoredOrder>,
        rows: List<OrderStatusRow>,
        notifs: List<StoredNotif>,
        nowMs: Long,
    ): StatusPlan {
        val byId = rows.associateBy { it.id }
        val created = mutableListOf<StoredNotif>()
        var completed = false
        val updated = orders.map { o ->
            val row = byId[o.id] ?: return@map o
            val stage = StageRules.stageOf(row.status)
            val pickup = row.pickupMethod?.takeIf { it.isNotBlank() } ?: o.pickup
            val next = o.copy(
                status = row.status?.takeIf { it.isNotBlank() } ?: o.status,
                stage = stage,
                pickup = pickup,
                refund = row.refund ?: o.refund,
                completedAt = if (stage == Stage.COMPLETED && o.stage != Stage.COMPLETED) nowMs else o.completedAt,
            )
            if (stage != null && stage != o.stage) {
                val id = notifId(o.id, stage)
                if (notifs.none { it.id == id } && created.none { it.id == id }) {
                    notifFor(o, stage, pickup, nowMs)?.let { created += it }
                }
                if (stage == Stage.COMPLETED) completed = true
            }
            // Refund baru ditandai selesai oleh admin: satu notifikasi per pesanan (anti-duplikat lewat id).
            if (row.refund == StageRules.REFUND_DONE && o.refund != StageRules.REFUND_DONE) {
                val id = notifId(o.id, StageRules.REFUND_STAGE)
                if (notifs.none { it.id == id } && created.none { it.id == id }) created += refundNotif(o, nowMs)
            }
            next
        }
        return StatusPlan(updated, created, completed)
    }
}
