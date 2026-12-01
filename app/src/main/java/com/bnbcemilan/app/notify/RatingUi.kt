package com.bnbcemilan.app.notify

/** Tahap penilaian langsung dari notifikasi "Pesanan Selesai". */
enum class RatingStage { ASK, SENDING, SENT, ERROR }

/** Keadaan tampilan bintang di notifikasi. [rating] 0 = belum dinilai. */
data class RatingUi(
    val rating: Int = 0,
    val comment: String? = null,
    val stage: RatingStage = RatingStage.ASK,
    val message: String? = null,
)

/** Teks notifikasi penilaian (murni, mudah dites). */
object RatingText {
    const val ASK = "Bagaimana jajananmu? Ketuk bintang untuk menilai."
    const val SENDING = "Mengirim penilaian…"
    const val ERROR_DEFAULT = "Gagal mengirim. Ketuk bintang untuk coba lagi."
    const val NO_TARGET = "Produk di pesanan ini tidak bisa dinilai."

    fun hint(ui: RatingUi): String = when (ui.stage) {
        RatingStage.ASK -> ASK
        RatingStage.SENDING -> SENDING
        RatingStage.SENT -> sent(ui.rating, ui.comment)
        RatingStage.ERROR -> ui.message?.takeIf { it.isNotBlank() } ?: ERROR_DEFAULT
    }

    fun sent(rating: Int, comment: String?): String {
        val base = "Terima kasih! Kamu memberi $rating bintang."
        return if (comment.isNullOrBlank()) "$base Mau tambah komentar?" else "$base Komentar ikut terkirim."
    }

    /** Satu-satunya jumlah bintang yang sah: 1..5. */
    fun validRating(value: Int): Boolean = value in 1..5
}
