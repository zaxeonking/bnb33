package com.bnbcemilan.app.domain.model

/** Satu opsi variasi. [price] dipakai bila grup tunggal; [extra] dipakai bila produk punya banyak grup. */
data class VariantOption(
    val id: String,
    val label: String,
    val price: Long? = null,
    val extra: Long? = null,
    val icon: String? = null,
)

data class VariantGroup(
    val title: String,
    val hint: String? = null,
    /** true -> label opsi dipakai sebagai nama item di keranjang. */
    val asName: Boolean = false,
    val options: List<VariantOption> = emptyList(),
)

data class Product(
    val id: String,
    val name: String,
    val category: String = "",
    val desc: String = "",
    val price: Long,
    val cartName: String? = null,
    val sku: String? = null,
    val isSold: Boolean = false,
    val sold: Long? = null,
    val ratingAvg: Double? = null,
    val ratingCount: Int? = null,
    val bestSeller: Int? = null,
    val variantGroups: List<VariantGroup> = emptyList(),
)

/** Hasil memilih opsi. Untuk banyak grup: id digabung "+", label digabung ", ", price = harga produk + Σextra. */
data class ResolvedOption(
    val id: String,
    val label: String,
    val price: Long?,
    val parts: List<VariantOption>,
)

/** Yang disimpan di penyimpanan lokal: hanya kunci, bukan nama/harga. */
data class CartEntry(
    val key: String,
    val productId: String,
    val optionId: String?,
    val qty: Int,
)

data class CartLine(
    val key: String,
    val product: Product,
    val option: ResolvedOption?,
    /** Nama di keranjang (label opsi bila grup asName). */
    val name: String,
    val variantLabel: String,
    /** Nama dasar & teks variasi untuk struk WhatsApp (variasi selalu terpisah dari nama). */
    val baseName: String,
    val variantText: String,
    val unitPrice: Long,
    val qty: Int,
    val subtotal: Long,
)
