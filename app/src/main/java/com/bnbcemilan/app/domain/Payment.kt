package com.bnbcemilan.app.domain

import com.bnbcemilan.app.core.Money

/** Port js/payment.js (hanya hitungan tampilan; server menghitung ulang nominal & status). */
object Payment {
    val CASH_DENOMINATIONS: List<Long> = listOf(5_000L, 10_000L, 20_000L, 50_000L, 100_000L, 150_000L, 200_000L)
    const val MAX_CASH = 10_000_000L
    const val MAX_PICK_BYTES = 20L * 1024 * 1024
    const val MAX_PROOF_BYTES = 1_500_000L
    const val MAX_SIDE = 1600

    enum class CashMode { EXACT, CHANGE }

    data class CashResult(val ok: Boolean, val received: Long, val change: Long, val error: String)

    /** Pecahan yang LEBIH BESAR dari total (uang pas punya tombol sendiri), maks 4. */
    fun quickAmounts(total: Long): List<Long> =
        CASH_DENOMINATIONS.filter { it > total }.take(4)

    fun cashCalc(total: Long, mode: CashMode?, received: Long?): CashResult {
        if (mode == CashMode.EXACT) return CashResult(true, total, 0L, "")
        if (mode != CashMode.CHANGE) {
            return CashResult(false, 0L, 0L, "Pilih Uang Pas atau Uang Kembali.")
        }
        if (received == null || received <= 0L) {
            return CashResult(false, 0L, 0L, "Pilih atau isi nominal uang yang akan Anda berikan.")
        }
        if (received > MAX_CASH) return CashResult(false, received, 0L, "Nominal terlalu besar.")
        if (received < total) {
            return CashResult(false, received, 0L, "Nominal kurang ${Money.formatRp(total - received)} dari total pesanan.")
        }
        return CashResult(true, received, received - total, "")
    }

    /** Ambil angka dari ketikan bebas ("50.000", "Rp 50000") -> Long, atau null. Maks 9 digit. */
    fun parseMoney(text: String?): Long? {
        val digits = (text ?: "").filter { it in '0'..'9' }.take(9)
        return if (digits.isEmpty()) null else digits.toLong()
    }
}
