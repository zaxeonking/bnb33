package com.bnbcemilan.app.domain

import com.bnbcemilan.app.data.api.ApiException
import com.bnbcemilan.app.data.store.StoredOrderItem
import com.bnbcemilan.app.domain.model.Product
import java.util.Locale

/** Satu produk yang bisa dinilai pada sebuah pesanan (varian berbeda dari produk sama = satu ulasan). */
data class ReviewTarget(val productId: String, val name: String)

/** Aturan ulasan (port `productOf` + validasi + terjemah pesan error). */
object ReviewRules {
    const val MAX_COMMENT = 500
    const val ERR_NO_RATING = "Pilih jumlah bintang dulu."

    private fun norm(s: String?): String = (s ?: "").trim().lowercase(Locale.ROOT)

    /**
     * Id produk untuk satu item pesanan. Pesanan baru membawa productId; pesanan lama tanpa productId
     * dicocokkan lewat nama (nama produk atau cartName). Null bila tak ketemu -> item tak bisa dinilai.
     */
    fun productOf(item: StoredOrderItem, products: List<Product>): String? {
        item.productId?.takeIf { it.isNotBlank() }?.let { return it }
        val n = norm(item.name)
        if (n.isEmpty()) return null
        return products.firstOrNull { norm(it.name) == n || norm(it.cartName) == n }?.id
    }

    /** Daftar produk unik (urutan pesanan) yang bisa dinilai. */
    fun targets(items: List<StoredOrderItem>, products: List<Product>): List<ReviewTarget> {
        val seen = LinkedHashMap<String, ReviewTarget>()
        for (item in items) {
            val pid = productOf(item, products) ?: continue
            if (!seen.containsKey(pid)) seen[pid] = ReviewTarget(pid, item.name.ifBlank { "Produk" })
        }
        return seen.values.toList()
    }

    /** Komentar dipangkas, maks 500 karakter; kosong -> null (tidak dikirim). */
    fun commentOrNull(text: String): String? = text.trim().take(MAX_COMMENT).ifEmpty { null }

    /** Pesan siap tampil. Kegagalan jaringan memakai pesan bawaan; kesalahan server diterjemahkan bila dikenali. */
    fun errorMessage(e: ApiException): String {
        if (e.kind != ApiException.Kind.SERVER) return e.userMessage
        val m = e.userMessage.lowercase(Locale.ROOT)
        return when (e.httpStatus) {
            400 -> when {
                m.contains("rating") || m.contains("bintang") -> "Pilih 1 sampai 5 bintang."
                m.contains("komentar") -> "Komentar maksimal $MAX_COMMENT karakter."
                else -> e.userMessage
            }
            403 -> when {
                m.contains("belum selesai") -> "Pesanan belum selesai. Ulasan bisa diberikan setelah pesanan selesai."
                m.contains("tidak ada") -> "Produk ini tidak ada di pesanan tersebut."
                else -> e.userMessage
            }
            404 -> "Pesanan tidak ditemukan di server."
            503 -> "Layanan ulasan sedang tidak tersedia. Coba lagi nanti."
            else -> e.userMessage
        }
    }
}
