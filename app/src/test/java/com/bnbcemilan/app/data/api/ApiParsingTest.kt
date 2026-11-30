package com.bnbcemilan.app.data.api

import com.bnbcemilan.app.domain.model.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiParsingTest {
    private val sample = """
    {
      "products": [
        {"id":"p1","name":"Ayam","category":"bakar","desc":"enak","price":"16000","isSold":false,
         "sold":125,"rating":{"avg":4.9,"count":24},"bestSeller":1,
         "variantGroups":[{"title":"Pilih Bagian","hint":"x","asName":false,
            "options":[{"id":"paha","label":"Paha","price":10000,"icon":"🍗"},{"id":"dada","label":"Dada","price":"10000"}]}],
         "fieldBaru":{"a":1}},
        {"id":"p2","name":"Tanpa Harga","price":null},
        {"id":"p3","name":"Habis","price":5000,"isSold":true,"variantGroups":null,"cartName":"HB"}
      ],
      "categories": [
        {"id":"bakar","name":"Bakar","emoji":"🔥","color":"#D97706","sort_order":2},
        {"id":"serundeng","name":"Serundeng","emoji":"🍚","color":"#556B2F","sort_order":"1"}
      ],
      "bestSellerReady": true,
      "bestSellerFill": false
    }
    """.trimIndent()

    private fun parse(text: String) =
        ApiJson.lenient.decodeFromString(ProductsResponse.serializer(), text).toCatalogData()

    @Test
    fun produk_valid_dipetakan_yangRusakDibuang() {
        val data = parse(sample)
        assertEquals(listOf("p1", "p3"), data.products.map { it.id })
    }

    @Test
    fun angkaStringDanAngkaSamaDiterima() {
        val p1 = parse(sample).products[0]
        assertEquals(16_000L, p1.price)
        assertEquals(125L, p1.sold)
        assertEquals(4.9, p1.ratingAvg!!, 0.0001)
        assertEquals(24, p1.ratingCount)
        assertEquals(1, p1.bestSeller)
        val options = p1.variantGroups[0].options
        assertEquals(2, options.size)
        assertEquals(10_000L, options[0].price)
        assertEquals(10_000L, options[1].price)
        assertEquals("🍗", options[0].icon)
    }

    @Test
    fun produkHabis_cartName_tanpaVariasi() {
        val p3 = parse(sample).products[1]
        assertTrue(p3.isSold)
        assertEquals("HB", p3.cartName)
        assertTrue(p3.variantGroups.isEmpty())
        assertNull(p3.sold)
        assertNull(p3.ratingAvg)
    }

    @Test
    fun kategori_diurutkanLewatSortOrder() {
        val data = parse(sample)
        assertEquals(listOf("serundeng", "bakar"), data.categories.map { it.id })
    }

    @Test
    fun bestSeller_hanyaBilaBooleanTrue() {
        val data = parse(sample)
        assertTrue(data.bestSellerReady)
        assertFalse(data.bestSellerFill)
        assertFalse(parse("""{"products":[],"bestSellerReady":"true"}""").bestSellerReady)
        assertFalse(parse("""{"products":[]}""").bestSellerReady)
    }

    @Test
    fun kategoriKosong_memakaiKategoriCadangan() {
        assertEquals(Category.FALLBACK, parse("""{"products":[],"categories":[]}""").categories)
        assertEquals(5, parse("""{}""").categories.size)
    }

    @Test
    fun bestSellerDiLuarRentang_diabaikan() {
        val data = parse("""{"products":[{"id":"a","name":"A","price":1000,"bestSeller":7}]}""")
        assertNull(data.products[0].bestSeller)
    }

    @Test
    fun idAngka_diubahJadiString() {
        val data = parse("""{"products":[{"id":42,"name":"A","price":1000}]}""")
        assertEquals("42", data.products[0].id)
    }

    @Test
    fun orderResult() {
        val r = Parsers.orderResult(
            """{"success":true,"order":{"id":"u-1","total":"20000","payment_method":"Cash","payment_status":"Belum Dibayar","cash_received":50000,"change_amount":30000}}""",
        )
        assertEquals("u-1", r.id)
        assertEquals(20_000L, r.total)
        assertEquals("Cash", r.paymentMethod)
        assertEquals(50_000L, r.cashReceived)
        assertEquals(30_000L, r.changeAmount)
    }

    @Test
    fun orderResult_qris_tanpaKembalian() {
        val r = Parsers.orderResult("""{"order":{"id":"u-2","total":5000,"payment_method":"QRIS","payment_status":"Menunggu Verifikasi","cash_received":null,"change_amount":null}}""")
        assertNull(r.cashReceived)
        assertNull(r.changeAmount)
    }

    @Test
    fun ulasan() {
        val byProduct = Parsers.productReviews(
            """{"reviews":[{"rating":5,"comment":"enak","created_at":"2026-11-01T10:00:00Z"},{"rating":4,"comment":null},{"comment":"tanpa rating"}]}""",
        )
        assertEquals(2, byProduct.size)
        assertEquals("enak", byProduct[0].comment)
        assertNull(byProduct[1].comment)

        val byOrder = Parsers.orderReviews("""{"reviews":[{"product_id":"p1","rating":5,"comment":"mantap"},{"rating":3}]}""")
        assertEquals(1, byOrder.size)
        assertEquals("p1", byOrder[0].productId)
    }

    @Test
    fun realtimeConfig() {
        val c = Parsers.realtimeConfig("""{"url":"https://x.supabase.co","anonKey":"sb_publishable_abc"}""")
        assertEquals("https://x.supabase.co", c.url)
        assertEquals("sb_publishable_abc", c.anonKey)
    }

    @Test
    fun realtimeConfig_menolakKunciRahasia() {
        try {
            Parsers.realtimeConfig("""{"url":"https://x.supabase.co","anonKey":"sb_secret_zzz"}""")
            org.junit.Assert.fail("Seharusnya ditolak")
        } catch (e: ApiException) {
            assertEquals("Konfigurasi realtime tidak valid.", e.userMessage)
        }
    }

    @Test
    fun statusRows() {
        val rows = Parsers.statusRows("""[{"id":"u-1","status":"Diproses","pickup_method":"Diantar"},{"status":"x"}]""")
        assertEquals(1, rows.size)
        assertEquals("Diproses", rows[0].status)
        assertEquals("Diantar", rows[0].pickupMethod)
        assertEquals(0, Parsers.statusRows("[]").size)
    }
}
