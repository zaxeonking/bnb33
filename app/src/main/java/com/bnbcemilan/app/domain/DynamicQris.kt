package com.bnbcemilan.app.domain

/** Aturan murni QRIS dinamis (port ensureDynamicQris di js/app.js). */
object DynamicQris {
    const val MSG_PRICE_CHANGED = "Harga menu baru saja berubah. Cek keranjang lagi sebelum membayar."

    sealed interface Outcome {
        /** [text] = isi QRIS bernominal yang digambar menjadi QR. */
        data class Ready(val text: String) : Outcome

        /** Harga/menu di server beda dengan keranjang: pelanggan jangan membayar dulu. */
        data class Blocked(val message: String) : Outcome

        /** Server/koneksi bermasalah: pakai QRIS statis, nominal diketik sendiri. */
        data object Failed : Outcome
    }

    fun fromResponse(localTotal: Long, serverTotal: Long, qris: String): Outcome = when {
        serverTotal != localTotal -> Outcome.Blocked(MSG_PRICE_CHANGED)
        qris.isBlank() -> Outcome.Failed
        else -> Outcome.Ready(qris)
    }

    fun fromError(httpStatus: Int, serverMessage: String): Outcome =
        if (httpStatus == 409) Outcome.Blocked(serverMessage) else Outcome.Failed
}
