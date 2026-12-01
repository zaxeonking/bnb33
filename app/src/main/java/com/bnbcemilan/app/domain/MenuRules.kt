package com.bnbcemilan.app.domain

import com.bnbcemilan.app.domain.model.Category
import com.bnbcemilan.app.domain.model.Product
import java.text.Normalizer

/** Chip kategori di layar Menu. [colorHex] dari database (bisa kosong/rusak → warna olive). */
data class MenuChip(
    val id: String,
    val name: String,
    val colorHex: String,
    val isBestSeller: Boolean = false,
)

data class MenuSection(
    val id: String,
    val title: String,
    /** Teks kecil di samping judul: "3 menu" / "bulan ini" / "bulan ini & 30 hari terakhir" / "". */
    val small: String,
    val products: List<Product>,
    val isBestSeller: Boolean = false,
    /** Kalimat di bawah judul Best Seller (null untuk kategori biasa). */
    val subtitle: String? = null,
)

/** Ikon keadaan kosong di layar Menu (digambar sebagai ikon vektor di UI). */
enum class EmptyIcon { SEARCH, MENU }

sealed interface MenuView {
    data class Sections(val sections: List<MenuSection>) : MenuView
    data class Empty(val icon: EmptyIcon, val title: String, val text: String) : MenuView
}

/** Port renderCategories / renderMenu / bestSellerMenuHtml / matches di js/app.js (tanpa HTML). */
object MenuRules {
    const val BS_CAT = "__best_seller"
    const val ALL_CAT = "all"

    const val BS_EMPTY_TITLE = "Belum ada best seller"
    const val BS_EMPTY_TEXT = "Pesanan selesai akan menentukan 3 menu terlaris. Yuk jadi yang pertama memesan!"

    private val diacritics = Regex("[\\u0300-\\u036f]")
    private val spaces = Regex("\\s+")

    /** huruf kecil, tanpa aksen, spasi dirapikan (sama dengan `norm` di web). */
    fun norm(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
            .replace(diacritics, "")
            .replace(spaces, " ")
            .trim()

    /** [q] sudah dinormalisasi. Semua kata harus ada di nama + deskripsi. */
    fun matches(p: Product, q: String): Boolean {
        if (q.isEmpty()) return true
        val hay = norm(p.name + " " + p.desc)
        return q.split(' ').all { hay.contains(it) }
    }

    /** Semua Menu → Best Seller (bila data penjualan siap) → kategori database. */
    fun chips(categories: List<Category>, bestSellerReady: Boolean): List<MenuChip> = buildList {
        add(MenuChip(ALL_CAT, "Semua Menu", "#2D2D2D"))
        if (bestSellerReady) add(MenuChip(BS_CAT, "Best Seller", "#D97706", isBestSeller = true))
        categories.forEach { add(MenuChip(it.id, it.name, it.color)) }
    }

    /** Kategori aktif yang sah: Best Seller tanpa data / kategori yang hilang → Semua Menu. */
    fun validCategory(current: String, categories: List<Category>, bestSellerReady: Boolean): String = when {
        current == ALL_CAT -> ALL_CAT
        current == BS_CAT -> if (bestSellerReady) BS_CAT else ALL_CAT
        categories.any { it.id == current } -> current
        else -> ALL_CAT
    }

    /** 3 produk terlaris: bestSeller bernilai 1..n (0/null = bukan), diurutkan naik. */
    fun bestSellers(products: List<Product>): List<Product> =
        products.filter { (it.bestSeller ?: 0) > 0 }.sortedBy { it.bestSeller ?: Int.MAX_VALUE }.take(3)

    fun view(
        products: List<Product>,
        categories: List<Category>,
        category: String,
        rawQuery: String,
        bestSellerFill: Boolean,
    ): MenuView {
        val q = norm(rawQuery)
        val shownQuery = rawQuery.trim()
        if (category == BS_CAT) return bestSellerView(products, q, shownQuery, bestSellerFill)

        val cats = if (category == ALL_CAT) categories else categories.filter { it.id == category }
        val sections = cats.mapNotNull { cat ->
            val list = products.filter { it.category == cat.id && matches(it, q) }
            if (list.isEmpty()) null
            else MenuSection(cat.id, cat.name, "${list.size} menu", list)
        }
        if (sections.isNotEmpty()) return MenuView.Sections(sections)

        val current = categories.firstOrNull { it.id == category }
        return when {
            q.isNotEmpty() -> MenuView.Empty(
                EmptyIcon.SEARCH, "Produk tidak ditemukan",
                "Tidak ada menu untuk “$shownQuery”" + (current?.let { " di kategori ${it.name}" } ?: "") +
                    ". Coba kata lain.",
            )
            current != null -> MenuView.Empty(
                EmptyIcon.MENU, "Menu ${current.name} segera hadir",
                "Sabar ya, kami sedang menyiapkan menu terbaik untukmu.",
            )
            else -> MenuView.Empty(EmptyIcon.MENU, "Menu belum tersedia", "")
        }
    }

    private fun bestSellerView(products: List<Product>, q: String, shownQuery: String, fill: Boolean): MenuView {
        val top = bestSellers(products)
        val list = top.filter { matches(it, q) }
        if (list.isEmpty() && q.isNotEmpty() && top.isNotEmpty()) {
            return MenuView.Empty(
                EmptyIcon.SEARCH, "Produk tidak ditemukan",
                "Tidak ada Best Seller untuk “$shownQuery”. Coba kata lain.",
            )
        }
        val small = if (top.isEmpty()) "" else if (fill) "bulan ini & 30 hari terakhir" else "bulan ini"
        val sub = if (fill) "Menu yang paling banyak dipesan belakangan ini!" else "Menu yang paling banyak dipesan bulan ini!"
        return MenuView.Sections(listOf(MenuSection(BS_CAT, "Best Seller", small, list, isBestSeller = true, subtitle = sub)))
    }

    /** "#D97706" / "D97706" / "#fff" → ARGB. Null bila tidak sah. */
    fun parseColor(hex: String?): Long? {
        var h = hex?.trim()?.removePrefix("#") ?: return null
        if (h.length == 3) h = h.map { "$it$it" }.joinToString("")
        if (h.length != 6 || h.any { it.lowercaseChar() !in "0123456789abcdef" }) return null
        return 0xFF000000L or h.toLong(16)
    }

    /** Nilai rating dengan satu angka desimal, titik sebagai pemisah (seperti toFixed(1)). */
    fun ratingText(avg: Double): String {
        val tenths = Math.round(avg * 10)
        return "${tenths / 10}.${tenths % 10}"
    }

    fun hasRating(p: Product): Boolean = (p.ratingCount ?: 0) > 0 && p.ratingAvg != null

    /** Jumlah bintang terisi (0..5) untuk ditampilkan sebagai ikon. */
    fun starCount(n: Int): Int = n.coerceIn(0, 5)

    /** Nama untuk toast/aksesibilitas (cartName bila ada). */
    fun displayName(p: Product): String = p.cartName?.takeIf { it.isNotEmpty() } ?: p.name
}

/** Pilihan di sheet variasi. Satu pilihan per grup; null = belum dipilih. */
object VariantPick {
    /** optionId gabungan ("goreng+pedas") bila semua grup sudah dipilih. */
    fun choice(selected: List<String?>): String? =
        if (selected.isNotEmpty() && selected.all { it != null }) selected.joinToString("+") { it!! } else null

    fun title(p: Product): String =
        if (p.variantGroups.size > 1) "Pilih Variasi" else p.variantGroups.firstOrNull()?.title ?: "Pilih"

    fun hint(p: Product): String =
        if (p.variantGroups.size > 1) "Pilih satu di setiap kelompok." else p.variantGroups.firstOrNull()?.hint ?: ""

    /** Teks tombol: belum lengkap → ajakan memilih; lengkap → harga. */
    fun buttonText(catalog: Catalog, p: Product, selected: List<String?>): String {
        val choice = choice(selected)
        val option = choice?.let { catalog.option(p, it) }
        if (option == null) return if (p.variantGroups.size > 1) "Pilih semua variasi dulu" else "Pilih salah satu dulu"
        return "Tambahkan ke Keranjang · " + com.bnbcemilan.app.core.Money.formatRp(catalog.unitPrice(p, option))
    }

    /** Toast setelah berhasil menambah item bervariasi. */
    fun addedText(catalog: Catalog, p: Product, optionId: String): String {
        val o = catalog.option(p, optionId)
        val asName = p.variantGroups.firstOrNull()?.asName == true
        val label = when {
            o == null -> MenuRules.displayName(p)
            asName -> o.label
            else -> MenuRules.displayName(p) + " · " + o.label
        }
        return "$label ditambahkan ✓"
    }
}
