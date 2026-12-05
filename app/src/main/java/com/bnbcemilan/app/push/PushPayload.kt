package com.bnbcemilan.app.push

import com.bnbcemilan.app.data.repo.StatusLogic
import com.bnbcemilan.app.data.repo.StatusPlan
import com.bnbcemilan.app.data.api.OrderStatusRow
import com.bnbcemilan.app.data.store.StoredNotif
import com.bnbcemilan.app.data.store.StoredOrder
import com.bnbcemilan.app.domain.Stage

/**
 * Isi pesan data FCM dari api/push-send. Sengaja tanpa nama/kelas pelanggan:
 * hanya id pesanan (UUID acak), tahap, teks status admin, dan cara pengambilan.
 */
data class PushPayload(
    val orderId: String,
    val stage: Stage,
    val status: String,
    val pickup: String?,
) {
    companion object {
        private val UUID = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

        /** Server hanya mengirim tahap yang perlu notifikasi (bukan PENDING). */
        private val NOTIFY = setOf(Stage.PROCESSING, Stage.READY, Stage.COMPLETED)

        private val CANONICAL = mapOf(
            Stage.PROCESSING to "Diproses",
            Stage.READY to "Siap",
            Stage.COMPLETED to "Selesai",
        )

        /** Null bila data tidak lengkap/tidak valid: pesan diabaikan, tidak crash. */
        fun parse(data: Map<String, String>): PushPayload? {
            val orderId = data["orderId"]?.trim()?.lowercase()?.takeIf { UUID.matches(it) } ?: return null
            val stage = data["stage"]?.trim()?.let { s -> Stage.entries.firstOrNull { it.name == s } } ?: return null
            if (stage !in NOTIFY) return null
            val status = data["status"]?.trim()?.take(60)?.takeIf { it.isNotEmpty() } ?: CANONICAL.getValue(stage)
            val pickup = data["pickup"]?.trim()?.take(30)?.takeIf { it.isNotEmpty() }
            return PushPayload(orderId, stage, status, pickup)
        }
    }
}

/**
 * Pengumuman dari api/push-broadcast (v25): pesan "notification" + data `type=broadcast`, `kind`, `notification_id`.
 * Saat app di depan, FCM memanggil onMessageReceived; saat di latar, sistem sendiri yang menampilkan notifikasinya
 * dan pengumuman masuk lewat [com.bnbcemilan.app.data.repo.InboxSync]. Tanpa `notification_id` tidak bisa
 * dicegah dobel, jadi diabaikan (kotak masuk server tetap mengambilnya bila tersimpan).
 */
data class BroadcastPayload(val notificationId: String, val kind: String, val title: String, val body: String) {
    companion object {
        private val UUID = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

        fun parse(data: Map<String, String>, title: String?, body: String?): BroadcastPayload? {
            if (data["type"] != "broadcast") return null
            val id = data["notification_id"]?.trim()?.lowercase()?.takeIf { UUID.matches(it) } ?: return null
            val t = title?.trim()?.take(80)?.takeIf { it.isNotEmpty() } ?: return null
            val b = body?.trim()?.take(300)?.takeIf { it.isNotEmpty() } ?: return null
            return BroadcastPayload(id, if (data["kind"] == "info") "info" else "broadcast", t, b)
        }
    }
}

/** Rencana penerapan satu pesan push, murni (tanpa jaringan/penyimpanan), memakai aturan yang sama dengan sinkron. */
object PushLogic {
    /**
     * Null bila pesanan tidak ada di perangkat ini, atau tahap pesan tidak lebih maju dari tahap saat ini
     * (pesan terlambat/berulang tidak boleh memundurkan tahap). Selebihnya sama dengan [StatusLogic.apply]:
     * notifikasi dibuat sekali per (pesanan, tahap).
     */
    fun plan(orders: List<StoredOrder>, notifs: List<StoredNotif>, p: PushPayload, nowMs: Long): StatusPlan? {
        val order = orders.firstOrNull { it.id == p.orderId } ?: return null
        val current = order.stage
        if (current != null && p.stage.ordinal <= current.ordinal) return null
        val row = OrderStatusRow(id = p.orderId, status = p.status, pickupMethod = p.pickup)
        return StatusLogic.apply(orders, listOf(row), notifs, nowMs)
    }
}
