package com.bnbcemilan.app.domain

import com.bnbcemilan.app.data.api.OrderItemRequest
import com.bnbcemilan.app.data.api.OrderRequest
import com.bnbcemilan.app.data.api.OrderResult
import com.bnbcemilan.app.data.api.PaymentRequest
import com.bnbcemilan.app.data.store.StoredOrder
import com.bnbcemilan.app.data.store.StoredOrderItem
import com.bnbcemilan.app.domain.model.CartLine

/** Cara pengambilan. [label] = nilai yang dikirim ke server dan dicetak di struk. */
enum class PickupMethod(val label: String) {
    SELF("Ambil sendiri"),
    DELIVERY("Diantar"),
}

enum class PayMethod { QRIS, CASH }

/** Ringkasan pembayaran untuk layar sukses & struk (angka dari server bila ada). */
data class PaySummary(
    val method: PayMethod,
    val cashMode: Payment.CashMode?,
    val total: Long,
    val received: Long,
    val change: Long,
)

/** Hasil validasi form: pesan/true = salah, null/false = benar. */
data class FormErrors(
    val name: Boolean,
    val kelas: String?,
    val method: Boolean,
    val cash: String?,
    val proof: Boolean,
) {
    val any: Boolean get() = name || kelas != null || method || cash != null || proof
}

/** Aturan murni checkout (port validateForm / validatePayment / sendOrder di js/app.js). */
object Checkout {
    const val MAX_NAME = 60
    const val MAX_NOTE = 200
    const val MAX_CUSTOM_DIGITS = 12

    const val ERR_NAME = "Nama wajib diisi."
    const val ERR_METHOD = "Pilih metode pembayaran."
    const val ERR_PROOF = "Bukti pembayaran wajib diunggah sebelum memesan."

    /** Dipakai saat server menolak bukti terlalu besar (413): kompres ulang lebih kecil. */
    const val SHRUNK_PROOF_BYTES = 900_000L

    /** Kode galat 409: harga/menu berubah -> muat ulang katalog & kembali ke keranjang. */
    val CATALOG_CHANGED_CODES: Set<String> = setOf("PRICE_CHANGED", "MENU_CHANGED", "MENU_UNAVAILABLE")

    fun isCatalogChanged(code: String?): Boolean = code != null && code in CATALOG_CHANGED_CODES

    fun validate(
        name: String,
        kelas: String,
        method: PayMethod?,
        cashMode: Payment.CashMode?,
        cashReceived: Long?,
        total: Long,
        hasProof: Boolean,
    ): FormErrors {
        val cash = if (method == PayMethod.CASH) {
            val r = Payment.cashCalc(total, cashMode, cashReceived)
            if (r.ok) null else r.error
        } else {
            null
        }
        return FormErrors(
            name = name.trim().isEmpty(),
            kelas = Kelas.errorFor(kelas),
            method = method == null,
            cash = cash,
            proof = method == PayMethod.QRIS && !hasProof,
        )
    }

    /** Hanya pilihan pelanggan; server menghitung kembalian & status pembayaran. Null bila belum lengkap. */
    fun paymentRequest(
        method: PayMethod?,
        cashMode: Payment.CashMode?,
        cashReceived: Long?,
        proofBase64: String?,
    ): PaymentRequest? = when (method) {
        PayMethod.QRIS -> proofBase64?.let { PaymentRequest.Qris(it) }
        PayMethod.CASH -> when (cashMode) {
            Payment.CashMode.EXACT -> PaymentRequest.CashExact
            Payment.CashMode.CHANGE -> cashReceived?.let { PaymentRequest.CashChange(it) }
            null -> null
        }
        null -> null
    }

    fun buildRequest(
        name: String,
        kelas: String,
        pickup: PickupMethod,
        note: String,
        lines: List<CartLine>,
        total: Long,
        payment: PaymentRequest,
    ): OrderRequest = OrderRequest(
        customerName = name.trim(),
        classCode = kelas.trim(),
        pickupMethod = pickup.label,
        note = note.trim().ifEmpty { null },
        items = lines.map { l ->
            OrderItemRequest(
                productId = l.product.id,
                name = l.baseName,
                variant = l.variantText.ifEmpty { null },
                optionId = l.option?.id,
                quantity = l.qty,
                unitPrice = l.unitPrice,
                subtotal = l.subtotal,
            )
        },
        subtotal = total,
        total = total,
        payment = payment,
    )

    /** Ringkasan pembayaran memakai angka dari server bila tersedia, kalau tidak hitungan lokal. */
    fun summarize(
        method: PayMethod,
        cashMode: Payment.CashMode?,
        localTotal: Long,
        localReceived: Long?,
        result: OrderResult,
    ): PaySummary {
        if (method == PayMethod.QRIS) {
            val total = if (result.total > 0L) result.total else localTotal
            return PaySummary(PayMethod.QRIS, null, total, 0L, 0L)
        }
        val exact = cashMode == Payment.CashMode.EXACT
        val received = result.cashReceived ?: if (exact) localTotal else (localReceived ?: localTotal)
        val change = result.changeAmount ?: if (exact) 0L else (received - localTotal)
        return PaySummary(PayMethod.CASH, cashMode, localTotal, received, change)
    }

    fun receiptPayment(p: PaySummary): PaymentSummary = when {
        p.method == PayMethod.QRIS -> PaymentSummary.Qris
        p.cashMode == Payment.CashMode.EXACT -> PaymentSummary.CashExact
        else -> PaymentSummary.CashChange(p.received, p.change)
    }

    fun storedOrder(
        result: OrderResult,
        name: String,
        pickup: PickupMethod,
        localTotal: Long,
        lines: List<CartLine>,
        nowMs: Long,
    ): StoredOrder = StoredOrder(
        id = result.id,
        name = name.trim(),
        pickup = pickup.label,
        total = if (result.total > 0L) result.total else localTotal,
        items = lines.map { StoredOrderItem(it.product.id, it.baseName, it.variantText.ifEmpty { null }, it.qty) },
        createdAt = nowMs,
    )

    /** Pilihan pecahan lama tak berlaku bila total berubah (tidak ada lagi di daftar cepat). */
    fun normalizeCashChoice(choice: Long?, custom: Boolean, total: Long): Long? =
        if (!custom && choice != null && choice !in Payment.quickAmounts(total)) null else choice
}
