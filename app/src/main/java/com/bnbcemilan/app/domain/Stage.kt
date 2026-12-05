package com.bnbcemilan.app.domain

import com.bnbcemilan.app.core.StoreConfig
import java.util.Locale

/** CANCELLED sengaja paling akhir: pesan push terlambat (ordinal lebih kecil) tidak menghidupkan lagi pesanan batal. */
enum class Stage { PENDING, PROCESSING, READY, COMPLETED, CANCELLED }

data class StageCopy(val title: String, val body: String)

/** Port js/live.js: status admin -> tahap, teks notifikasi, label. */
object StageRules {
    private val CANCELLED_STAGE = Regex("batal|cancel")
    private val COMPLETED = Regex("selesai|complete|done")
    private val PROCESSING = Regex("proses|processing|disiapkan|dimasak")
    private val READY = Regex("^siap|ready")
    private val PENDING = Regex("^baru|pending|menunggu")

    /**
     * Urutan pengecekan penting: "disiapkan" (PROCESSING) tidak boleh dianggap "siap" (READY).
     * Null bila status tak dikenal -> tanpa notifikasi, tampilkan teks status asli.
     */
    fun stageOf(status: String?): Stage? {
        val t = (status ?: "").trim().lowercase(Locale.ROOT)
        return when {
            CANCELLED_STAGE.containsMatchIn(t) -> Stage.CANCELLED
            COMPLETED.containsMatchIn(t) -> Stage.COMPLETED
            PROCESSING.containsMatchIn(t) -> Stage.PROCESSING
            READY.containsMatchIn(t) -> Stage.READY
            PENDING.containsMatchIn(t) -> Stage.PENDING
            else -> null
        }
    }

    private val CANCELLED = Regex("batal|cancel")

    /** Status "Dibatalkan" dari server. */
    fun isCancelled(status: String?): Boolean =
        CANCELLED.containsMatchIn((status ?: "").trim().lowercase(Locale.ROOT))

    const val REFUND_NOTE = "Sudah membayar via QRIS? Hubungi penjual untuk pengembalian dana."

    /** Catatan refund hanya untuk pesanan QRIS yang dibatalkan. Tanpa janji refund otomatis. */
    fun refundNote(payment: String?, status: String?): String? =
        if (payment == "QRIS" && isCancelled(status)) REFUND_NOTE else null

    /** Pesan WhatsApp ke admin untuk pengembalian dana pesanan QRIS yang dibatalkan (web v27). */
    fun refundMessage(orderId: String, total: Long): String =
        "Halo Admin BnB Cemilan, saya ingin mengajukan pengembalian dana.\n" +
            "Pesanan: ${shortId(orderId)}\n" +
            "Total: ${com.bnbcemilan.app.core.Money.formatRp(total)}\n" +
            "Pembayaran: QRIS (pesanan dibatalkan)"

    fun copyFor(stage: Stage?, pickup: String?): StageCopy? = when (stage) {
        Stage.PENDING -> StageCopy("Menunggu Konfirmasi", "Pesananmu sedang menunggu konfirmasi.")
        Stage.PROCESSING -> StageCopy("Pesanan Diproses", "Pesananmu sedang disiapkan oleh tim BnB Cemilan.")
        Stage.READY ->
            if (pickup == "Diantar") {
                StageCopy("Pesanan Siap Diantar!", "Pesananmu sudah selesai disiapkan dan siap diantar\nke alamat tujuan.")
            } else {
                StageCopy("Pesanan Siap Diambil!", "Pesananmu sudah selesai disiapkan.\nSilakan datang untuk mengambil pesananmu.")
            }
        Stage.COMPLETED -> StageCopy("Pesanan Selesai!", "Terima kasih sudah memesan di BnB Cemilan.\nSemoga kamu menikmati pesananmu!")
        Stage.CANCELLED -> StageCopy("Pesanan Dibatalkan", "Pesananmu sudah dibatalkan.")
        null -> null
    }

    /** Label tahap di kartu pesanan; tahap tak dikenal -> teks status asli. */
    fun stageLabel(stage: Stage?, pickup: String?, rawStatus: String?): String = when (stage) {
        Stage.READY -> if (pickup == "Diantar") "Siap diantar" else "Siap diambil"
        Stage.PENDING -> "Menunggu konfirmasi"
        Stage.PROCESSING -> "Disiapkan"
        Stage.COMPLETED -> "Selesai"
        Stage.CANCELLED -> "Dibatalkan"
        null -> rawStatus?.takeIf { it.isNotEmpty() } ?: "Menunggu status"
    }

    /** "3f2a9c1e-..." -> "#3F2A9C" */
    fun shortId(id: String): String =
        "#" + id.replace("-", "").take(6).uppercase(Locale.ROOT)

    /** Pesanan aktif = belum selesai DAN umur < 2 hari. */
    fun isActive(stage: Stage?, createdAtMs: Long, nowMs: Long): Boolean =
        stage != Stage.COMPLETED && stage != Stage.CANCELLED && nowMs - createdAtMs < StoreConfig.ACTIVE_MS

    /** Batas pembatalan; aturan resmi dijaga database (`cancel_order`, 08_CANCEL_ORDER.sql). */
    const val CANCEL_MS = 3L * 3600 * 1000

    /** Tombol "Batalkan Pesanan": hanya saat masih Menunggu konfirmasi dan umur < 3 jam. */
    fun canCancel(stage: Stage?, createdAtMs: Long, nowMs: Long): Boolean =
        stage == Stage.PENDING && nowMs - createdAtMs < CANCEL_MS

    const val MSG_CANCELLED = "Pesanan dibatalkan."
    const val MSG_CANCELLED_QRIS =
        "Pesanan dibatalkan. Jika kamu sudah membayar via QRIS, hubungi penjual untuk pengembalian dana."
    const val MSG_CANCEL_FAILED = "Pesanan gagal dibatalkan."
    const val MSG_CANCEL_OFFLINE = "Pesanan gagal dibatalkan. Periksa koneksi lalu coba lagi."

    /** Pesan untuk kode hasil `cancel_order` selain "ok". */
    fun cancelFailureMessage(code: String?): String = when (code) {
        "expired" -> "Pesanan sudah lebih dari 3 jam dan tidak bisa dibatalkan."
        "final" -> "Pesanan ini sudah selesai atau sudah dibatalkan."
        "processed" -> "Pesanan sudah diproses dan tidak bisa dibatalkan."
        "notfound" -> "Pesanan tidak ditemukan."
        else -> MSG_CANCEL_FAILED
    }

    fun cancelSuccessMessage(payment: String?): String =
        if (payment == "QRIS") MSG_CANCELLED_QRIS else MSG_CANCELLED
}
