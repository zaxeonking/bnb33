package com.bnbcemilan.app.domain

import com.bnbcemilan.app.core.StoreConfig
import com.bnbcemilan.app.domain.model.CartEntry
import com.bnbcemilan.app.domain.model.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CartRulesTest {
    private val c = TestData.catalog
    private val empty = emptyList<CartEntry>()

    @Test
    fun key_memakaiSkuBilaAda() {
        assertEquals("ayam:paha", CartRules.key(TestData.ayam, "paha"))
        assertEquals("kerupuk:-", CartRules.key(TestData.kerupuk, null))
        assertEquals("S1:-", CartRules.key(TestData.skuA, null))
        assertEquals("S1:-", CartRules.key(TestData.skuB, null))
    }

    @Test
    fun add_variasiWajibValid() {
        assertNull(CartRules.add(c, empty, "ayam", null))
        assertNull(CartRules.add(c, empty, "ayam", "sayap"))
        val ok = CartRules.add(c, empty, "ayam", "paha")
        assertNotNull(ok)
        assertEquals("ayam:paha", ok!![0].key)
        assertEquals(1, ok[0].qty)
    }

    @Test
    fun add_produkHabisAtauTidakAda_ditolak() {
        assertNull(CartRules.add(c, empty, "habis", null))
        assertNull(CartRules.add(c, empty, "tidak-ada", null))
    }

    @Test
    fun add_dua_kali_menaikkanQty() {
        var e = CartRules.add(c, empty, "kerupuk", null)!!
        e = CartRules.add(c, e, "kerupuk", null)!!
        assertEquals(1, e.size)
        assertEquals(2, e[0].qty)
    }

    @Test
    fun add_produkTanpaVariasi_optionIdDiabaikan() {
        val e = CartRules.add(c, empty, "kerupuk", "xyz")!!
        assertEquals("kerupuk:-", e[0].key)
        assertNull(e[0].optionId)
    }

    @Test
    fun add_variasiBerbeda_barisBerbeda() {
        var e = CartRules.add(c, empty, "ayam", "paha")!!
        e = CartRules.add(c, e, "ayam", "dada")!!
        assertEquals(2, e.size)
    }

    @Test
    fun add_skuSama_digabung() {
        var e = CartRules.add(c, empty, "a1", null)!!
        e = CartRules.add(c, e, "a2", null)!!
        assertEquals(1, e.size)
        assertEquals(2, e[0].qty)
        assertEquals("a1", e[0].productId)
    }

    @Test
    fun add_batasBarisMaksimal() {
        val products = (1..(StoreConfig.MAX_LINES + 1)).map { Product(id = "p$it", name = "P$it", price = 1_000L) }
        val cat = Catalog(products)
        var e = empty
        for (i in 1..StoreConfig.MAX_LINES) e = CartRules.add(cat, e, "p$i", null)!!
        assertEquals(StoreConfig.MAX_LINES, e.size)
        assertNull(CartRules.add(cat, e, "p${StoreConfig.MAX_LINES + 1}", null))
        val again = CartRules.add(cat, e, "p1", null)
        assertNotNull(again)
        assertEquals(2, again!!.first { it.productId == "p1" }.qty)
    }

    @Test
    fun qty_batas99DanHapusBilaNol() {
        var e = CartRules.add(c, empty, "kerupuk", null)!!
        e = CartRules.setQty(e, "kerupuk:-", 500)
        assertEquals(99, e[0].qty)
        e = CartRules.inc(e, "kerupuk:-")
        assertEquals(99, e[0].qty)
        e = CartRules.setQty(e, "kerupuk:-", 2)
        e = CartRules.dec(e, "kerupuk:-")
        assertEquals(1, e[0].qty)
        e = CartRules.dec(e, "kerupuk:-")
        assertEquals(0, e.size)
    }

    @Test
    fun remove_dan_keyTakDikenal() {
        val e = CartRules.add(c, empty, "kerupuk", null)!!
        assertEquals(e, CartRules.inc(e, "tidak-ada"))
        assertEquals(e, CartRules.setQty(e, "tidak-ada", 5))
        assertEquals(0, CartRules.remove(e, "kerupuk:-").size)
    }

    @Test
    fun lines_asNameMemakaiLabelOpsiSebagaiNama() {
        val e = CartRules.add(c, empty, "nasi", "jeruk")!!
        val l = CartRules.lines(c, e)[0]
        assertEquals("Nasi Daun Jeruk", l.name)
        assertEquals("", l.variantLabel)
        assertEquals("Nasi", l.baseName)
        assertEquals("Nasi Daun Jeruk", l.variantText)
        assertEquals(6_000L, l.unitPrice)
    }

    @Test
    fun lines_variasiBiasa_namaTetapVariasiTerpisah() {
        val e = CartRules.add(c, empty, "ayam", "paha")!!
        val l = CartRules.lines(c, e)[0]
        assertEquals("Ayam", l.name)
        assertEquals("Paha", l.variantLabel)
        assertEquals("Paha", l.variantText)
    }

    @Test
    fun lines_cartNameDipakaiBilaAda() {
        val e = CartRules.add(c, empty, "kerupuk", null)!!
        val l = CartRules.lines(c, e)[0]
        assertEquals("Krupuk", l.name)
        assertEquals("Krupuk", l.baseName)
        assertEquals("", l.variantText)
    }

    @Test
    fun total_dan_count() {
        var e = CartRules.add(c, empty, "kerupuk", null)!!
        e = CartRules.add(c, e, "kerupuk", null)!!
        e = CartRules.add(c, e, "ayam", "paha")!!
        e = CartRules.add(c, e, "mie", "kuah+pedas")!!
        assertEquals(4, CartRules.count(e))
        assertEquals(6_000L + 10_000L + 14_500L, CartRules.total(c, e))
        assertEquals(3, CartRules.lines(c, e).size)
        assertEquals(6_000L, CartRules.lines(c, e)[0].subtotal)
    }

    @Test
    fun sanitize_buangEntriTakValid() {
        val entries = listOf(
            CartEntry("kerupuk:-", "kerupuk", null, 2),   // valid
            CartEntry("habis:-", "habis", null, 1),       // habis
            CartEntry("hilang:-", "hilang", null, 1),     // produk hilang
            CartEntry("ayam:sayap", "ayam", "sayap", 1),  // variasi tak valid
            CartEntry("ayam:-", "ayam", null, 1),         // variasi wajib tapi kosong
            CartEntry("ayam:paha", "ayam", "paha", 0),    // qty 0
            CartEntry("ayam:dada", "ayam", "dada", 3),    // valid
        )
        val out = CartRules.sanitize(c, entries)
        assertEquals(listOf("kerupuk:-", "ayam:dada"), out.map { it.key })
    }

    @Test
    fun lines_membuangEntriYangMenjadiHabis() {
        val before = Catalog(listOf(TestData.kerupuk))
        val e = CartRules.add(before, empty, "kerupuk", null)!!
        val after = Catalog(listOf(TestData.kerupuk.copy(isSold = true)))
        assertEquals(0, CartRules.lines(after, e).size)
        assertEquals(0L, CartRules.total(after, e))
    }
}
