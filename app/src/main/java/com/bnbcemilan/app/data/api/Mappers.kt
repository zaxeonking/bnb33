package com.bnbcemilan.app.data.api

import com.bnbcemilan.app.domain.model.Category
import com.bnbcemilan.app.domain.model.Product
import com.bnbcemilan.app.domain.model.VariantGroup
import com.bnbcemilan.app.domain.model.VariantOption
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/** Hanya boolean JSON sungguhan `true` (string "true" tidak dihitung), sama dengan `=== true` di web. */
private fun JsonElement?.isTrueBoolean(): Boolean {
    val p = this as? JsonPrimitive ?: return false
    return !p.isString && p.booleanOrNull == true
}

/** Null bila data produk tidak layak tampil (tanpa id, nama, atau harga). */
fun ProductDto.toDomain(): Product? {
    val pid = id.asStringOrNull()?.takeIf { it.isNotBlank() } ?: return null
    val pname = name?.takeIf { it.isNotBlank() } ?: return null
    val pprice = price.asLongOrNull() ?: return null
    return Product(
        id = pid,
        name = pname,
        category = category.asStringOrNull() ?: "",
        desc = desc ?: "",
        price = pprice,
        cartName = cartName?.takeIf { it.isNotBlank() },
        sku = sku?.takeIf { it.isNotBlank() },
        isSold = isSold.asBool(),
        sold = sold.asLongOrNull(),
        ratingAvg = rating?.avg.asDoubleOrNull(),
        ratingCount = rating?.count.asIntOrNull(),
        bestSeller = bestSeller.asIntOrNull()?.takeIf { it in 1..3 },
        variantGroups = (variantGroups ?: emptyList()).map { it.toDomain() },
    )
}

fun VariantGroupDto.toDomain(): VariantGroup = VariantGroup(
    title = title ?: "",
    hint = hint?.takeIf { it.isNotBlank() },
    asName = asName.asBool(),
    options = (options ?: emptyList()).mapNotNull { it.toDomain() },
)

fun VariantOptionDto.toDomain(): VariantOption? {
    val oid = id.asStringOrNull()?.takeIf { it.isNotBlank() } ?: return null
    val olabel = label?.takeIf { it.isNotBlank() } ?: return null
    return VariantOption(
        id = oid,
        label = olabel,
        price = price.asLongOrNull(),
        extra = extra.asLongOrNull(),
        icon = icon?.takeIf { it.isNotBlank() },
    )
}

fun CategoryDto.toDomain(): Category? {
    val cid = id.asStringOrNull()?.takeIf { it.isNotBlank() } ?: return null
    val cname = name?.takeIf { it.isNotBlank() } ?: return null
    return Category(
        id = cid,
        name = cname,
        emoji = emoji ?: "",
        color = color ?: "",
        sortOrder = sortOrder.asIntOrNull(),
    )
}

/** Kategori kosong -> kategori cadangan. Best seller hanya aktif bila server mengirim boolean `true`. */
fun ProductsResponse.toCatalogData(): CatalogData {
    val cats = (categories ?: emptyList())
        .mapNotNull { it.toDomain() }
        .sortedBy { it.sortOrder ?: Int.MAX_VALUE }
    return CatalogData(
        products = (products ?: emptyList()).mapNotNull { it.toDomain() },
        categories = cats.ifEmpty { Category.FALLBACK },
        bestSellerReady = bestSellerReady.isTrueBoolean(),
        bestSellerFill = bestSellerFill.isTrueBoolean(),
    )
}
