package com.bnbcemilan.app.domain

import com.bnbcemilan.app.core.StoreConfig
import com.bnbcemilan.app.domain.model.CartEntry
import com.bnbcemilan.app.domain.model.CartLine
import com.bnbcemilan.app.domain.model.Product
import com.bnbcemilan.app.domain.model.ResolvedOption

/**
 * Port `Cart` di js/cart.js sebagai fungsi murni atas daftar [CartEntry] yang tidak dapat diubah.
 * Setiap operasi mengembalikan daftar baru.
 */
object CartRules {

    data class Resolved(val product: Product, val option: ResolvedOption?)

    /** Kunci keranjang: produk ber-sku sama digabung. */
    fun key(product: Product, optionId: String?): String =
        (product.sku?.takeIf { it.isNotEmpty() } ?: product.id) + ":" + (optionId ?: "-")

    /** Null bila produk hilang/habis atau variasi tak valid (item harus dibuang). */
    fun resolve(catalog: Catalog, entry: CartEntry): Resolved? {
        val product = catalog.product(entry.productId) ?: return null
        if (product.isSold) return null
        val hasGroup = product.variantGroups.isNotEmpty()
        val option = if (hasGroup) catalog.option(product, entry.optionId) else null
        if (hasGroup && option == null) return null
        return Resolved(product, option)
    }

    /** Buang entri tak valid (qty <= 0, produk hilang/habis, variasi tak valid). Dipakai saat memuat & saat katalog berubah. */
    fun sanitize(catalog: Catalog, entries: List<CartEntry>): List<CartEntry> =
        entries.filter { it.qty > 0 && resolve(catalog, it) != null }

    /**
     * Tambah 1 ke keranjang. Null bila ditolak: produk tidak ada/habis, variasi wajib belum valid,
     * atau sudah [StoreConfig.MAX_LINES] baris. Qty dibatasi [StoreConfig.MAX_QTY].
     */
    fun add(catalog: Catalog, entries: List<CartEntry>, productId: String, optionId: String?): List<CartEntry>? {
        val product = catalog.product(productId) ?: return null
        if (product.isSold) return null
        val hasGroup = product.variantGroups.isNotEmpty()
        if (hasGroup && catalog.option(product, optionId) == null) return null
        val storedOption = if (hasGroup) optionId else null
        val key = key(product, storedOption)
        val found = entries.any { it.key == key }
        if (found) {
            return entries.map {
                if (it.key == key) it.copy(qty = (it.qty + 1).coerceAtMost(StoreConfig.MAX_QTY)) else it
            }
        }
        if (entries.size >= StoreConfig.MAX_LINES) return null
        return entries + CartEntry(key = key, productId = productId, optionId = storedOption, qty = 1)
    }

    /** qty <= 0 menghapus baris. */
    fun setQty(entries: List<CartEntry>, key: String, qty: Int): List<CartEntry> {
        if (entries.none { it.key == key }) return entries
        if (qty <= 0) return entries.filter { it.key != key }
        val capped = qty.coerceAtMost(StoreConfig.MAX_QTY)
        return entries.map { if (it.key == key) it.copy(qty = capped) else it }
    }

    fun change(entries: List<CartEntry>, key: String, delta: Int): List<CartEntry> {
        val current = entries.firstOrNull { it.key == key } ?: return entries
        return setQty(entries, key, current.qty + delta)
    }

    fun inc(entries: List<CartEntry>, key: String) = change(entries, key, 1)
    fun dec(entries: List<CartEntry>, key: String) = change(entries, key, -1)
    fun remove(entries: List<CartEntry>, key: String) = setQty(entries, key, 0)

    fun lines(catalog: Catalog, entries: List<CartEntry>): List<CartLine> =
        entries.mapNotNull { e ->
            val r = resolve(catalog, e) ?: return@mapNotNull null
            val product = r.product
            val option = r.option
            val group = product.variantGroups.firstOrNull()
            val unit = catalog.unitPrice(product, option)
            val base = product.cartName?.takeIf { it.isNotEmpty() } ?: product.name
            val name = if (option != null && group != null && group.asName) option.label else base
            val variantLabel = if (option != null && !(group?.asName ?: false)) option.label else ""
            CartLine(
                key = e.key,
                product = product,
                option = option,
                name = name,
                variantLabel = variantLabel,
                baseName = base,
                variantText = option?.label ?: "",
                unitPrice = unit,
                qty = e.qty,
                subtotal = unit * e.qty,
            )
        }

    fun count(entries: List<CartEntry>): Int = entries.sumOf { it.qty }

    fun total(catalog: Catalog, entries: List<CartEntry>): Long =
        lines(catalog, entries).sumOf { it.subtotal }
}
