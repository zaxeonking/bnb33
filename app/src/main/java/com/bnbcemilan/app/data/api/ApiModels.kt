package com.bnbcemilan.app.data.api

import com.bnbcemilan.app.domain.model.Category
import com.bnbcemilan.app.domain.model.Product

/** Hasil katalog yang sudah dipetakan ke model domain. */
data class CatalogData(
    val products: List<Product>,
    val categories: List<Category>,
    val bestSellerReady: Boolean,
    val bestSellerFill: Boolean,
)

/** Pesanan yang tersimpan di server (respons 201 POST /api/orders). */
data class OrderResult(
    val id: String,
    val total: Long,
    val paymentMethod: String?,
    val paymentStatus: String?,
    val cashReceived: Long?,
    val changeAmount: Long?,
)

data class ProductReview(val rating: Int, val comment: String?, val createdAt: String?)

data class OrderReview(val productId: String, val rating: Int, val comment: String?)

data class RealtimeConfig(val url: String, val anonKey: String)

/**
 * [refund]: null = server tidak mengirim `refund_state` (SQL 11 belum dijalankan / push). Selain itu
 * [com.bnbcemilan.app.domain.StageRules.REFUND_NONE], "Perlu Refund" atau "Sudah Direfund".
 */
data class OrderStatusRow(val id: String, val status: String?, val pickupMethod: String?, val refund: String? = null)

/** Pengumuman umum dari GET /api/notifications (`items`): kind "broadcast" atau "info". */
data class InboxItem(val id: String, val kind: String, val title: String, val body: String, val createdAt: String?)

/** Notifikasi status pesanan dari GET /api/notifications (`orders`). */
data class InboxOrderItem(val orderId: String, val stage: String, val title: String, val body: String, val createdAt: String?)

data class InboxResponse(val items: List<InboxItem>, val orders: List<InboxOrderItem>)

/** Jawaban POST /api/qris. */
data class QrisResult(val total: Long, val qris: String)

/** Isi permintaan POST /api/orders (bentuk persis kontrak di dokumen 05). */
data class OrderRequest(
    val customerName: String,
    val classCode: String,
    /** "Ambil sendiri" atau "Diantar". */
    val pickupMethod: String,
    val note: String?,
    val items: List<OrderItemRequest>,
    val subtotal: Long,
    val total: Long,
    val payment: PaymentRequest,
    /** UUID dibuat di perangkat (v20). Kirim ulang dengan id sama = server menjawab sukses tanpa pesanan kedua. Null = tidak dikirim. */
    val orderId: String? = null,
)

data class OrderItemRequest(
    val productId: String,
    val name: String,
    val variant: String?,
    val optionId: String?,
    val quantity: Int,
    val unitPrice: Long,
    val subtotal: Long,
)

sealed class PaymentRequest {
    /** [proofBase64]: JPEG base64 tanpa awalan "data:". */
    data class Qris(val proofBase64: String) : PaymentRequest()
    data object CashExact : PaymentRequest()
    data class CashChange(val received: Long) : PaymentRequest()
}
