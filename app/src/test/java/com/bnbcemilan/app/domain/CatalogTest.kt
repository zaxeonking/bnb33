package com.bnbcemilan.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CatalogTest {
    private val c = TestData.catalog

    @Test
    fun product_dicariLewatId() {
        assertEquals("Ayam", c.product("ayam")?.name)
        assertNull(c.product("tidak-ada"))
        assertNull(c.product(null))
    }

    @Test
    fun option_satuGrup() {
        val o = c.option(TestData.ayam, "paha")
        assertNotNull(o)
        assertEquals("paha", o!!.id)
        assertEquals("Paha", o.label)
        assertEquals(10_000L, o.price)
        assertNull(c.option(TestData.ayam, "sayap"))
        assertNull(c.option(TestData.ayam, null))
    }

    @Test
    fun option_produkTanpaVariasi_null() {
        assertNull(c.option(TestData.kerupuk, "apa-saja"))
    }

    @Test
    fun option_banyakGrup_gabungDenganPlus() {
        val o = c.option(TestData.mie, "kuah+pedas")
        assertNotNull(o)
        assertEquals("kuah+pedas", o!!.id)
        assertEquals("Kuah, Pedas", o.label)
        assertEquals(12_000L + 500L + 2_000L, o.price)
        assertEquals(2, o.parts.size)
    }

    @Test
    fun option_banyakGrup_tanpaExtra_hargaProduk() {
        val o = c.option(TestData.mie, "goreng+tidak-pedas")
        assertEquals(12_000L, o!!.price)
    }

    @Test
    fun option_banyakGrup_takValid() {
        assertNull(c.option(TestData.mie, "kuah"))
        assertNull(c.option(TestData.mie, "kuah+pedas+goreng"))
        assertNull(c.option(TestData.mie, "kuah+xx"))
        assertNull(c.option(TestData.mie, "xx+pedas"))
        assertNull(c.option(TestData.mie, null))
    }

    @Test
    fun unitPrice_pakaiHargaOpsiBilaAda() {
        assertEquals(6_000L, c.unitPrice(TestData.nasi, c.option(TestData.nasi, "jeruk")))
        assertEquals(14_500L, c.unitPrice(TestData.mie, c.option(TestData.mie, "kuah+pedas")))
    }

    @Test
    fun unitPrice_opsiTanpaHarga_hargaProduk() {
        assertEquals(4_000L, c.unitPrice(TestData.es, c.option(TestData.es, "manis")))
        assertEquals(3_000L, c.unitPrice(TestData.kerupuk, null))
    }
}
