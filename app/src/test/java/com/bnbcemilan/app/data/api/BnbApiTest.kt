package com.bnbcemilan.app.data.api

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BnbApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: BnbApi
    private val client = OkHttpClient()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = BnbApi(client, server.url("/").toString().trimEnd('/'))
    }

    @After
    fun tearDown() {
        try {
            server.shutdown()
        } catch (e: Exception) {
            // sudah dimatikan di tes
        }
    }

    private fun expectApiException(block: suspend () -> Unit): ApiException = runBlocking {
        var err: ApiException? = null
        try {
            block()
        } catch (e: ApiException) {
            err = e
        }
        assertNotNull("Seharusnya melempar ApiException", err)
        err!!
    }

    private val order = OrderRequest(
        customerName = "Budi", classCode = "X-E4", pickupMethod = "Diantar", note = null,
        items = listOf(OrderItemRequest("k", "Krupuk", null, null, 1, 3_000L, 3_000L)),
        subtotal = 3_000L, total = 3_000L, payment = PaymentRequest.CashExact,
    )

    @Test
    fun getProducts_berhasil() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"products":[{"id":"p1","name":"Ayam","price":16000}],"categories":[]}"""))
        val res = runBlocking { api.getProducts() }
        assertEquals(1, res.toCatalogData().products.size)
        val req = server.takeRequest()
        assertEquals("GET", req.method)
        assertEquals("/api/products", req.path)
    }

    @Test
    fun getProducts_bodyRusak_jadiErrorParse() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("bukan json"))
        val e = expectApiException { api.getProducts() }
        assertEquals(ApiException.Kind.PARSE, e.kind)
        assertEquals(ApiErrors.MSG_PARSE, e.userMessage)
    }

    @Test
    fun postOrder_201() {
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"success":true,"order":{"id":"u-1","total":3000,"payment_method":"Cash","payment_status":"Belum Dibayar"}}"""))
        val r = runBlocking { api.postOrder(order) }
        assertEquals("u-1", r.id)
        val req = server.takeRequest()
        assertEquals("POST", req.method)
        assertEquals("/api/orders", req.path)
        val body = req.body.readUtf8()
        assertTrue(body.contains("\"customer_name\":\"Budi\""))
        assertTrue(body.contains("\"cash_mode\":\"exact\""))
        assertTrue(req.getHeader("Content-Type")!!.startsWith("application/json"))
    }

    @Test
    fun postOrder_409_membawaCodeDanPesanServer() {
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"error":"Harga berubah. Silakan periksa keranjang.","code":"PRICE_CHANGED"}"""))
        val e = expectApiException { api.postOrder(order) }
        assertEquals(409, e.httpStatus)
        assertEquals("PRICE_CHANGED", e.code)
        assertEquals("Harga berubah. Silakan periksa keranjang.", e.userMessage)
    }

    @Test
    fun postOrder_403_nightLock() {
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"error":"Pemesanan tutup pukul 01.00–05.59 WIB."}"""))
        val e = expectApiException { api.postOrder(order) }
        assertEquals(403, e.httpStatus)
        assertNull(e.code)
    }

    @Test
    fun reviews_queryParameter() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"reviews":[{"rating":5,"comment":"enak"}]}"""))
        val list = runBlocking { api.getReviewsByProduct("p 1") }
        assertEquals(1, list.size)
        assertEquals("/api/reviews?product_id=p%201", server.takeRequest().path)

        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"reviews":[]}"""))
        runBlocking { api.getReviewsByOrder("uuid-1") }
        assertEquals("/api/reviews?order_id=uuid-1", server.takeRequest().path)
    }

    @Test
    fun postReview_berhasil_dan_ditolak() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"success":true,"review":{}}"""))
        runBlocking { api.postReview("o1", "p1", 5, null) }
        assertTrue(server.takeRequest().body.readUtf8().contains("\"comment\":null"))

        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"error":"Pesanan belum selesai."}"""))
        val e = expectApiException { api.postReview("o1", "p1", 5, "x") }
        assertEquals("Pesanan belum selesai.", e.userMessage)
    }

    @Test
    fun realtimeConfig_kunciRahasiaDitolak() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"url":"https://x.supabase.co","anonKey":"sb_secret_zzz"}"""))
        expectApiException { api.realtimeConfig() }
    }

    @Test
    fun serverMati_jadiErrorJaringan() {
        server.shutdown()
        val e = expectApiException { api.getProducts() }
        assertEquals(ApiException.Kind.NETWORK, e.kind)
        assertEquals(ApiErrors.MSG_NETWORK, e.userMessage)
    }

    @Test
    fun supabase_ordersStatus_headerDanBody() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""[{"id":"u-1","status":"Diproses","pickup_method":"Diantar"}]"""))
        val cfg = RealtimeConfig(server.url("/").toString().trimEnd('/'), "eyJhbGciOi.test")
        val rest = SupabaseRest(client, { cfg })
        val rows = runBlocking { rest.getOrdersStatus(listOf("u-1", "u-1", " ")) }
        assertEquals(1, rows.size)
        assertEquals("Diproses", rows[0].status)
        val req = server.takeRequest()
        assertEquals("/rest/v1/rpc/get_orders_status", req.path)
        assertEquals("eyJhbGciOi.test", req.getHeader("apikey"))
        assertEquals("Bearer eyJhbGciOi.test", req.getHeader("Authorization"))
        assertEquals("{\"p_ids\":[\"u-1\"]}", req.body.readUtf8())
    }

    @Test
    fun supabase_kunciBaru_tanpaBearer_dan_batas20() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("[]"))
        val cfg = RealtimeConfig(server.url("/").toString().trimEnd('/'), "sb_publishable_abc")
        val rest = SupabaseRest(client, { cfg })
        val ids = (1..30).map { "id$it" }
        runBlocking { rest.getOrdersStatus(ids) }
        val req = server.takeRequest()
        assertNull(req.getHeader("Authorization"))
        val body = req.body.readUtf8()
        assertTrue(body.contains("\"id20\""))
        assertTrue(!body.contains("\"id21\""))
    }

    @Test
    fun supabase_daftarKosong_tanpaPanggilan() {
        var dipanggil = false
        val rest = SupabaseRest(client, { dipanggil = true; RealtimeConfig("http://x", "k") })
        val rows = runBlocking { rest.getOrdersStatus(emptyList()) }
        assertEquals(0, rows.size)
        assertTrue(!dipanggil)
        assertEquals(0, server.requestCount)
    }
}
