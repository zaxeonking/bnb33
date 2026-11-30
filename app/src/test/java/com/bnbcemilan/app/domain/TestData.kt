package com.bnbcemilan.app.domain

import com.bnbcemilan.app.domain.model.Product
import com.bnbcemilan.app.domain.model.VariantGroup
import com.bnbcemilan.app.domain.model.VariantOption

/** Katalog contoh untuk tes (meniru bentuk data web: satu grup, banyak grup, asName, sku, habis). */
object TestData {
    val ayam = Product(
        id = "ayam", name = "Ayam", price = 10_000L,
        variantGroups = listOf(
            VariantGroup(
                title = "Pilih Bagian Ayam",
                options = listOf(
                    VariantOption(id = "paha", label = "Paha", price = 10_000L),
                    VariantOption(id = "dada", label = "Dada", price = 10_000L),
                ),
            ),
        ),
    )

    val nasi = Product(
        id = "nasi", name = "Nasi", price = 5_000L,
        variantGroups = listOf(
            VariantGroup(
                title = "Pilih Jenis Nasi",
                asName = true,
                options = listOf(
                    VariantOption(id = "putih", label = "Nasi Putih", price = 5_000L),
                    VariantOption(id = "jeruk", label = "Nasi Daun Jeruk", price = 6_000L),
                ),
            ),
        ),
    )

    val mie = Product(
        id = "mie", name = "Mie", price = 12_000L,
        variantGroups = listOf(
            VariantGroup(
                title = "Jenis Masakan",
                options = listOf(
                    VariantOption(id = "goreng", label = "Goreng"),
                    VariantOption(id = "kuah", label = "Kuah", extra = 500L),
                ),
            ),
            VariantGroup(
                title = "Tingkat Kepedasan",
                options = listOf(
                    VariantOption(id = "tidak-pedas", label = "Tidak Pedas"),
                    VariantOption(id = "pedas", label = "Pedas", extra = 2_000L),
                ),
            ),
        ),
    )

    /** Satu grup, opsi tanpa harga -> memakai harga produk. */
    val es = Product(
        id = "es", name = "Es Teh", price = 4_000L,
        variantGroups = listOf(
            VariantGroup(
                title = "Gula",
                options = listOf(VariantOption(id = "manis", label = "Manis")),
            ),
        ),
    )

    val kerupuk = Product(id = "kerupuk", name = "Kerupuk Besar", cartName = "Krupuk", price = 3_000L)
    val habis = Product(id = "habis", name = "Habis", price = 1_000L, isSold = true)
    val skuA = Product(id = "a1", name = "Kopi A", sku = "S1", price = 7_000L)
    val skuB = Product(id = "a2", name = "Kopi B", sku = "S1", price = 7_000L)

    val catalog = Catalog(listOf(ayam, nasi, mie, es, kerupuk, habis, skuA, skuB))
}
