package com.bnbcemilan.app.domain

import com.bnbcemilan.app.domain.model.Category
import com.bnbcemilan.app.domain.model.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuRulesTest {
    private val cats = listOf(
        Category("serundeng", "Serundeng", "🍚", "#556B2F"),
        Category("bakar", "Bakar-bakaran", "🔥", "#D97706"),
        Category("camilan", "Camilan", "🍟", "#D97706"),
    )
    private val a = Product(id = "a", name = "Ayam Serundeng", desc = "Gurih manis", category = "serundeng", price = 10_000, bestSeller = 2)
    private val b = Product(id = "b", name = "Sate Bakar", desc = "Pedas", category = "bakar", price = 12_000, bestSeller = 1)
    private val c = Product(id = "c", name = "Café Crème", desc = "", category = "bakar", price = 8_000)
    private val d = Product(id = "d", name = "Tahu", category = "bakar", price = 3_000, bestSeller = 3)
    private val e = Product(id = "e", name = "Tempe", category = "bakar", price = 3_000, bestSeller = 4)
    private val z = Product(id = "z", name = "Nol", category = "bakar", price = 1, bestSeller = 0)
    private val all = listOf(a, b, c, d, e, z)

    @Test fun norm_lowercase_noAccent_spaces() {
        assertEquals("cafe creme enak", MenuRules.norm("  Café   CRÈME\tenak "))
    }

    @Test fun matches_allWords_nameOrDesc() {
        assertTrue(MenuRules.matches(a, ""))
        assertTrue(MenuRules.matches(a, "ayam"))
        assertTrue(MenuRules.matches(a, "ayam manis"))
        assertFalse(MenuRules.matches(a, "ayam pedas"))
        assertTrue(MenuRules.matches(c, MenuRules.norm("creme")))
    }

    @Test fun chips_order_withAndWithoutBestSeller() {
        val with = MenuRules.chips(cats, bestSellerReady = true)
        assertEquals(listOf(MenuRules.BS_CAT, MenuRules.ALL_CAT, "serundeng", "bakar", "camilan"), with.map { it.id })
        assertTrue(with[0].isBestSeller)
        val without = MenuRules.chips(cats, bestSellerReady = false)
        assertEquals(MenuRules.ALL_CAT, without.first().id)
        assertEquals("Semua Menu", without.first().name)
    }

    @Test fun validCategory_fallsBackToAll() {
        assertEquals(MenuRules.ALL_CAT, MenuRules.validCategory(MenuRules.BS_CAT, cats, false))
        assertEquals(MenuRules.BS_CAT, MenuRules.validCategory(MenuRules.BS_CAT, cats, true))
        assertEquals("bakar", MenuRules.validCategory("bakar", cats, false))
        assertEquals(MenuRules.ALL_CAT, MenuRules.validCategory("hilang", cats, true))
    }

    @Test fun bestSellers_top3_sorted_ignoresZero() {
        assertEquals(listOf("b", "a", "d"), MenuRules.bestSellers(all).map { it.id })
    }

    @Test fun view_all_groupsByCategory_skipsEmpty() {
        val v = MenuRules.view(all, cats, MenuRules.ALL_CAT, "", false) as MenuView.Sections
        assertEquals(listOf("serundeng", "bakar"), v.sections.map { it.id })
        assertEquals("1 menu", v.sections[0].small)
        assertEquals("5 menu", v.sections[1].small)
    }

    @Test fun view_search_notFound_inCategory() {
        val v = MenuRules.view(all, cats, "bakar", " xyz ", false) as MenuView.Empty
        assertEquals("Produk tidak ditemukan", v.title)
        assertEquals("Tidak ada menu untuk “xyz” di kategori Bakar-bakaran. Coba kata lain atau pilih Semua Menu.", v.text)
    }

    @Test fun view_search_notFound_all() {
        val v = MenuRules.view(all, cats, MenuRules.ALL_CAT, "xyz", false) as MenuView.Empty
        assertEquals("Tidak ada menu untuk “xyz”. Coba kata lain atau pilih Semua Menu.", v.text)
    }

    @Test fun view_emptyCategory_comingSoon() {
        val v = MenuRules.view(all, cats, "camilan", "", false) as MenuView.Empty
        assertEquals("🍟", v.icon)
        assertEquals("Menu Camilan segera hadir", v.title)
    }

    @Test fun view_noProducts_all() {
        val v = MenuRules.view(emptyList(), cats, MenuRules.ALL_CAT, "", false) as MenuView.Empty
        assertEquals("Menu belum tersedia", v.title)
    }

    @Test fun view_bestSeller_titles() {
        val month = (MenuRules.view(all, cats, MenuRules.BS_CAT, "", false) as MenuView.Sections).sections.single()
        assertEquals("bulan ini", month.small)
        assertEquals("Menu yang paling banyak dipesan bulan ini!", month.subtitle)
        assertEquals(3, month.products.size)
        val fill = (MenuRules.view(all, cats, MenuRules.BS_CAT, "", true) as MenuView.Sections).sections.single()
        assertEquals("bulan ini & 30 hari terakhir", fill.small)
        assertEquals("Menu yang paling banyak dipesan belakangan ini!", fill.subtitle)
    }

    @Test fun view_bestSeller_emptyData_showsEmptySection() {
        val s = (MenuRules.view(listOf(c), cats, MenuRules.BS_CAT, "", false) as MenuView.Sections).sections.single()
        assertTrue(s.isBestSeller)
        assertTrue(s.products.isEmpty())
        assertEquals("", s.small)
    }

    @Test fun view_bestSeller_searchMiss() {
        val v = MenuRules.view(all, cats, MenuRules.BS_CAT, "kopi", false) as MenuView.Empty
        assertEquals("Tidak ada Best Seller untuk “kopi”. Coba kata lain atau pilih Semua Menu.", v.text)
    }

    @Test fun parseColor_variants() {
        assertEquals(0xFFD97706L, MenuRules.parseColor("#D97706"))
        assertEquals(0xFFD97706L, MenuRules.parseColor("d97706"))
        assertEquals(0xFFFFFFFFL, MenuRules.parseColor("#fff"))
        assertNull(MenuRules.parseColor(""))
        assertNull(MenuRules.parseColor("#12345"))
        assertNull(MenuRules.parseColor("#GGGGGG"))
        assertNull(MenuRules.parseColor(null))
    }

    @Test fun ratingText_oneDecimal() {
        assertEquals("4.9", MenuRules.ratingText(4.94))
        assertEquals("5.0", MenuRules.ratingText(5.0))
        assertEquals("4.0", MenuRules.ratingText(3.96))
    }

    @Test fun hasRating_needsCount() {
        assertFalse(MenuRules.hasRating(a))
        assertFalse(MenuRules.hasRating(a.copy(ratingAvg = 4.0, ratingCount = 0)))
        assertTrue(MenuRules.hasRating(a.copy(ratingAvg = 4.0, ratingCount = 2)))
    }

    @Test fun stars_clamped() {
        assertEquals("★★★☆☆", MenuRules.stars(3))
        assertEquals("☆☆☆☆☆", MenuRules.stars(-1))
        assertEquals("★★★★★", MenuRules.stars(9))
    }
}

class VariantPickTest {
    private val cat = TestData.catalog

    @Test fun choice_requiresAll() {
        assertNull(VariantPick.choice(listOf(null)))
        assertNull(VariantPick.choice(listOf("goreng", null)))
        assertNull(VariantPick.choice(emptyList()))
        assertEquals("goreng+pedas", VariantPick.choice(listOf("goreng", "pedas")))
    }

    @Test fun titleAndHint() {
        assertEquals("Pilih Variasi", VariantPick.title(TestData.mie))
        assertEquals("Pilih satu di setiap kelompok.", VariantPick.hint(TestData.mie))
        assertEquals("Pilih Bagian Ayam", VariantPick.title(TestData.ayam))
        assertEquals("", VariantPick.hint(TestData.ayam))
    }

    @Test fun buttonText_states() {
        assertEquals("Pilih salah satu dulu", VariantPick.buttonText(cat, TestData.ayam, listOf(null)))
        assertEquals("Pilih semua variasi dulu", VariantPick.buttonText(cat, TestData.mie, listOf("kuah", null)))
        assertEquals("Tambahkan ke Keranjang · Rp14.500", VariantPick.buttonText(cat, TestData.mie, listOf("kuah", "pedas")))
        assertEquals("Tambahkan ke Keranjang · Rp4.000", VariantPick.buttonText(cat, TestData.es, listOf("manis")))
    }

    @Test fun addedText_asNameAndNormal() {
        assertEquals("Nasi Daun Jeruk ditambahkan ✓", VariantPick.addedText(cat, TestData.nasi, "jeruk"))
        assertEquals("Ayam · Paha ditambahkan ✓", VariantPick.addedText(cat, TestData.ayam, "paha"))
        assertEquals("Mie · Goreng, Pedas ditambahkan ✓", VariantPick.addedText(cat, TestData.mie, "goreng+pedas"))
    }
}
