package com.bnbcemilan.app.core

/**
 * Format uang & jumlah terjual. Tidak memakai locale perangkat supaya hasilnya selalu sama
 * (titik sebagai pemisah ribuan, seperti toLocaleString('id-ID') di web).
 */
object Money {
    /** 12000 -> "Rp12.000". Angka negatif -> "Rp-1.000" (sama dengan web). */
    fun formatRp(amount: Long): String {
        val negative = amount < 0
        val digits = if (negative) (-amount).toString() else amount.toString()
        val sb = StringBuilder()
        for (i in digits.indices) {
            if (i > 0 && (digits.length - i) % 3 == 0) sb.append('.')
            sb.append(digits[i])
        }
        return "Rp" + (if (negative) "-" else "") + sb.toString()
    }

    /** 125 -> "125", 1000 -> "1RB+", 10500 -> "10RB+". */
    fun soldCount(n: Long): String =
        if (n >= 1000) "${n / 1000}RB+" else n.toString()

    /** 125 -> "125 terjual", 1500 -> "1RB+ terjual". */
    fun soldText(n: Long): String = soldCount(n) + " terjual"
}
