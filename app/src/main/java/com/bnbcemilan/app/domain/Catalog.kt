package com.bnbcemilan.app.domain

import com.bnbcemilan.app.domain.model.Product
import com.bnbcemilan.app.domain.model.ResolvedOption

/** Port `Catalog` di js/cart.js: grup variasi, pemilihan opsi, harga satuan. */
class Catalog(val products: List<Product>) {

    fun product(id: String?): Product? =
        if (id == null) null else products.firstOrNull { it.id == id }

    /** Opsi variasi sesuai [optionId], atau null bila produk tanpa variasi / id tidak valid. */
    fun option(product: Product, optionId: String?): ResolvedOption? {
        val groups = product.variantGroups
        if (groups.isEmpty()) return null
        if (groups.size == 1) {
            val o = groups[0].options.firstOrNull { it.id == optionId } ?: return null
            return ResolvedOption(id = o.id, label = o.label, price = o.price, parts = listOf(o))
        }
        val ids = (optionId ?: "").split("+")
        if (ids.size != groups.size) return null
        val parts = groups.mapIndexed { i, g -> g.options.firstOrNull { it.id == ids[i] } }
        if (parts.any { it == null }) return null
        val real = parts.filterNotNull()
        return ResolvedOption(
            id = optionId ?: "",
            label = real.joinToString(", ") { it.label },
            price = product.price + real.sumOf { it.extra ?: 0L },
            parts = real,
        )
    }

    fun unitPrice(product: Product, option: ResolvedOption?): Long =
        option?.price ?: product.price
}
