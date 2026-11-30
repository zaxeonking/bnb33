package com.bnbcemilan.app.domain

import com.bnbcemilan.app.core.StoreConfig
import java.util.Locale

enum class Stage { PENDING, PROCESSING, READY, COMPLETED }

data class StageCopy(val title: String, val body: String)

/** Port js/live.js: status admin -> tahap, teks notifikasi, label. */
object StageRules {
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
            COMPLETED.containsMatchIn(t) -> Stage.COMPLETED
            PROCESSING.containsMatchIn(t) -> Stage.PROCESSING
            READY.containsMatchIn(t) -> Stage.READY
            PENDING.containsMatchIn(t) -> Stage.PENDING
            else -> null
        }
    }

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
        null -> null
    }

    /** Label tahap di kartu pesanan; tahap tak dikenal -> teks status asli. */
    fun stageLabel(stage: Stage?, pickup: String?, rawStatus: String?): String = when (stage) {
        Stage.READY -> if (pickup == "Diantar") "Siap diantar" else "Siap diambil"
        Stage.PENDING -> "Menunggu konfirmasi"
        Stage.PROCESSING -> "Disiapkan"
        Stage.COMPLETED -> "Selesai"
        null -> rawStatus?.takeIf { it.isNotEmpty() } ?: "Menunggu status"
    }

    /** "3f2a9c1e-..." -> "#3F2A9C" */
    fun shortId(id: String): String =
        "#" + id.replace("-", "").take(6).uppercase(Locale.ROOT)

    /** Pesanan aktif = belum selesai DAN umur < 2 hari. */
    fun isActive(stage: Stage?, createdAtMs: Long, nowMs: Long): Boolean =
        stage != Stage.COMPLETED && nowMs - createdAtMs < StoreConfig.ACTIVE_MS
}
