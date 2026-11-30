package com.bnbcemilan.app.domain

import com.bnbcemilan.app.core.Money
import com.bnbcemilan.app.core.StoreConfig
import com.bnbcemilan.app.domain.model.CartLine

sealed class PaymentSummary {
    data object Qris : PaymentSummary()
    data object CashExact : PaymentSummary()
    data class CashChange(val received: Long, val change: Long) : PaymentSummary()
}

/** Struk WhatsApp, format persis web (js/app.js buildMessage). */
object Receipt {

    fun paymentLine(payment: PaymentSummary?): String = when (payment) {
        null -> ""
        PaymentSummary.Qris -> "Pembayaran: QRIS (bukti sudah diunggah, menunggu verifikasi)"
        PaymentSummary.CashExact -> "Pembayaran: Cash — Uang pas"
        is PaymentSummary.CashChange ->
            "Pembayaran: Cash — Uang diberikan ${Money.formatRp(payment.received)}, kembalian ${Money.formatRp(payment.change)}"
    }

    /** [pickup]: "Diantar" atau "Ambil sendiri" (nilai lain dianggap "Ambil sendiri"). */
    fun build(
        name: String,
        kelas: String,
        pickup: String,
        note: String,
        lines: List<CartLine>,
        total: Long,
        payment: PaymentSummary?,
    ): String {
        val out = mutableListOf<String>()
        out += "*PESANAN BnB CEMILAN*"
        out += ""
        out += "Nama Pemesan: ${name.trim()}"
        out += "Kelas: ${kelas.trim()}"
        out += "Pengambilan: ${if (pickup == "Diantar") "Diantar" else "Ambil sendiri"}"
        out += "Catatan: ${note.trim().ifEmpty { "-" }}"
        out += ""
        out += "*DAFTAR PESANAN*"
        out += ""
        lines.forEachIndexed { i, l ->
            out += "${i + 1}. ${l.baseName}"
            out += "   Variasi: ${l.variantText.ifEmpty { "-" }}"
            out += "   Jumlah: ${l.qty}"
            out += "   Harga: ${Money.formatRp(l.unitPrice)}"
            out += "   Subtotal: ${Money.formatRp(l.subtotal)}"
            out += ""
        }
        out += "Total Pembayaran: ${Money.formatRp(total)}"
        val payLine = paymentLine(payment)
        if (payLine.isNotEmpty()) out += payLine
        out += ""
        out += "Terima kasih telah memesan di ${StoreConfig.NAME}!"
        return out.joinToString("\n")
    }

    /** Setara encodeURIComponent di JavaScript (UTF-8, spasi -> %20). */
    fun encodeUriComponent(s: String): String {
        val hex = "0123456789ABCDEF"
        val unreserved = "-_.!~*'()"
        val sb = StringBuilder()
        for (b in s.toByteArray(Charsets.UTF_8)) {
            val v = b.toInt() and 0xFF
            val ch = v.toChar()
            val plain = (ch in 'A'..'Z') || (ch in 'a'..'z') || (ch in '0'..'9') || unreserved.indexOf(ch) >= 0
            if (v < 128 && plain) {
                sb.append(ch)
            } else {
                sb.append('%')
                sb.append(hex[v shr 4])
                sb.append(hex[v and 0x0F])
            }
        }
        return sb.toString()
    }

    fun whatsappUrl(message: String): String =
        "https://wa.me/${StoreConfig.WHATSAPP_NUMBER}?text=${encodeUriComponent(message)}"
}
