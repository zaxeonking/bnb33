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
    /** Tahap notifikasi (bukan [Stage]): id notifikasi "<orderId>:REFUNDED", sama dengan server (api/push-send.js). */
    const val REFUND_STAGE = "REFUNDED"
    val REFUND_DONE_COPY = StageCopy("Refund Selesai", "Dana pesananmu sudah dikembalikan oleh penjual.")
    /** Tahap notifikasi lain (bukan [Stage]); id notifikasi "<orderId>:<TAHAP>", sama dengan server (api/push-send.js). */
    const val PAYMENT_REJECTED_STAGE = "PAYMENT_REJECTED"
    val PAYMENT_REJECTED_COPY = StageCopy("Pembayaran Ditolak", "Bukti pembayaran QRIS-mu belum bisa diverifikasi. Hubungi penjual untuk bantuan.")

    /** Pengingat menilai pesanan: sekali, 24 jam setelah selesai, hanya bila belum dinilai (lokal, tanpa server). */
    const val RATE_REMINDER_STAGE = "RATE_REMINDER"
    const val RATE_REMINDER_DELAY_MS = 24L * 3600 * 1000
    /** Bila HP mati/Doze membuat pengingat terlambat lebih dari ini, dilewati saja (sudah tidak relevan). */
    const val RATE_REMINDER_MAX_LATE_MS = 3L * 24 * 3600 * 1000
    fun rateReminderCopy(shortId: String) = StageCopy("Bagaimana pesananmu?", "Yuk beri penilaian untuk pesanan $shortId. Ulasanmu membantu BnB Cemilan jadi lebih baik.")

    const val REFUND_DONE_NOTE = "Refund selesai. Dana pesanan ini sudah dikembalikan oleh penjual."

    /** Nilai `refund` pesanan (v28): "none" = server memastikan tidak ada dana yang perlu dikembalikan. */
    const val REFUND_NONE = "none"
    const val REFUND_NEEDED = "Perlu Refund"
    const val REFUND_DONE = "Sudah Direfund"

    /** Pesanan QRIS dibatalkan yang pantas ditampilkan dengan progres refund (refund null = belum diketahui, dianggap perlu). */
    fun isQrisCancel(payment: String?, status: String?, refund: String?): Boolean =
        isCancelled(status) && refund != REFUND_NONE && isQrisPayment(payment, refund)

    /**
     * Pesanan QRIS. Pesanan lama yang metode bayarnya tidak tercatat di HP ([payment] null) dianggap QRIS bila server
     * sudah menyatakan ada refund ("Perlu Refund"/"Sudah Direfund"; server hanya mengirim itu untuk QRIS).
     */
    private fun isQrisPayment(payment: String?, refund: String?): Boolean =
        payment == "QRIS" || (payment == null && (refund == REFUND_NEEDED || refund == REFUND_DONE))

    fun isRefunded(payment: String?, status: String?, refund: String?): Boolean =
        isQrisCancel(payment, status, refund) && refund == REFUND_DONE

    /** Catatan refund hanya untuk pesanan QRIS yang dibatalkan. Tanpa janji refund otomatis. */
    fun refundNote(payment: String?, status: String?, refund: String? = null): String? = when {
        !isQrisCancel(payment, status, refund) -> null
        refund == REFUND_DONE -> REFUND_DONE_NOTE
        else -> REFUND_NOTE
    }

    /** Pemantauan pesanan QRIS dibatalkan yang refund-nya belum ditandai selesai oleh admin: maks. 30 hari. */
    const val REFUND_WATCH_MS = 30L * 24 * 3600 * 1000

    fun awaitingRefund(stage: Stage?, payment: String?, refund: String?, createdAtMs: Long, nowMs: Long): Boolean =
        stage == Stage.CANCELLED && (isQrisPayment(payment, refund) || (payment == null && refund == null)) &&
            refund != REFUND_DONE &&
            // "none" untuk pesanan yang tercatat QRIS di HP tetap dicek ulang (maks. 30 hari): jawaban "none" yang basi
            // (mis. SQL belum lengkap / pembayaran sempat Ditolak) tidak boleh menyangkut selamanya. Metode bayar tak
            // tercatat + "none" berhenti dipantau seperti semula.
            (refund != REFUND_NONE || payment == "QRIS") &&
            nowMs - createdAtMs < REFUND_WATCH_MS

    /** Pesan WhatsApp ke admin untuk pengembalian dana pesanan QRIS yang dibatalkan (web v27). */
    fun refundMessage(orderId: String, total: Long): String =
        "Halo Admin BnB Cemilan, saya ingin mengajukan pengembalian dana.\n" +
            "Pesanan: ${shortId(orderId)}\n" +
            "Total: ${com.bnbcemilan.app.core.Money.formatRp(total)}\n" +
            "Pembayaran: QRIS (pesanan dibatalkan)"

    fun copyFor(stage: Stage?, pickup: String?, payment: String? = null): StageCopy? = when (stage) {
        Stage.PENDING -> StageCopy("Menunggu Konfirmasi", "Pesananmu sedang menunggu konfirmasi.")
        Stage.PROCESSING -> StageCopy("Pesanan Diproses", "Pesananmu sedang disiapkan oleh tim BnB Cemilan.")
        Stage.READY ->
            if (pickup == "Diantar") {
                StageCopy("Pesanan Siap Diantar!", "Pesananmu sudah selesai disiapkan dan siap diantar\nke alamat tujuan.")
            } else {
                StageCopy("Pesanan Siap Diambil!", "Pesananmu sudah selesai disiapkan.\nSilakan datang untuk mengambil pesananmu.")
            }
        Stage.COMPLETED -> StageCopy("Pesanan Selesai!", "Terima kasih sudah memesan di BnB Cemilan.\nSemoga kamu menikmati pesananmu!")
        Stage.CANCELLED ->
            if (payment == "QRIS") {
                StageCopy("Pesanan Dibatalkan", "Pesananmu sudah dibatalkan. Hubungi penjual untuk pengembalian dana.")
            } else {
                StageCopy("Pesanan Dibatalkan", "Pesananmu sudah dibatalkan.")
            }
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
