package com.bnbcemilan.app.domain

/** Aturan tampilan stepper tahap pesanan (tab Pesanan). */
object OrderView {
    /** Menunggu · Disiapkan · Siap diambil/diantar · Selesai. */
    fun stepLabels(pickup: String?): List<String> = listOf(
        "Menunggu",
        "Disiapkan",
        if (pickup == "Diantar") "Siap diantar" else "Siap diambil",
        "Selesai",
    )

    /** Pesanan QRIS dibatalkan (v28): Pesanan -> Dibatalkan -> Refund -> Selesai. */
    val REFUND_STEPS = listOf("Pesanan", "Dibatalkan", "Refund", "Selesai")

    /** Langkah "Refund" aktif selama admin belum menandai sudah direfund. */
    const val REFUND_PENDING_INDEX = 2

    /** Indeks langkah aktif; -1 bila tahap tak dikenal (tampilkan teks status asli, tanpa stepper). */
    fun stepIndex(stage: Stage?): Int = when (stage) {
        Stage.PENDING -> 0
        Stage.PROCESSING -> 1
        Stage.READY -> 2
        Stage.COMPLETED -> 3
        Stage.CANCELLED, null -> -1
    }
}
