package com.bnbcemilan.app.data.api

import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Klien 5 endpoint Vercel (`/api/...`). Semua fungsi melempar [ApiException] bila gagal;
 * `userMessage`-nya siap tampil. [baseUrl] = API_BASE_URL (tanpa rahasia).
 */
class BnbApi(
    private val client: OkHttpClient,
    baseUrl: String,
    private val json: Json = ApiJson.lenient,
) {
    private val base: HttpUrl = baseUrl.trim().trimEnd('/').toHttpUrl()
    private val caller = HttpCaller(client, json)
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    /** Unggah bukti QRIS (base64 ≤ ±2 MB) butuh waktu lebih lama. */
    private val uploadClient: OkHttpClient by lazy {
        client.newBuilder()
            .callTimeout(90, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    /** QRIS dinamis: batas tunggu 12 detik (sama dengan web), setelah itu pakai QRIS statis. */
    private val qrisClient: OkHttpClient by lazy {
        client.newBuilder().callTimeout(12, TimeUnit.SECONDS).build()
    }

    private fun url(path: String, query: Map<String, String> = emptyMap()): HttpUrl {
        val b = base.newBuilder()
        path.split('/').filter { it.isNotEmpty() }.forEach { b.addPathSegment(it) }
        query.forEach { (k, v) -> b.addQueryParameter(k, v) }
        return b.build()
    }

    private fun get(url: HttpUrl): Request =
        Request.Builder().url(url).header("Accept", "application/json").get().build()

    private fun post(url: HttpUrl, body: String): Request =
        Request.Builder().url(url).header("Accept", "application/json")
            .post(body.toRequestBody(jsonType)).build()

    suspend fun getProducts(): ProductsResponse =
        caller.send(get(url("api/products"))) { json.decodeFromString(ProductsResponse.serializer(), it) }

    suspend fun postOrder(order: OrderRequest): OrderResult =
        caller.send(post(url("api/orders"), Parsers.orderRequestJson(order).toString()), uploadClient) {
            Parsers.orderResult(it, json)
        }

    /** QRIS bernominal; total dihitung server dari harga di database. */
    suspend fun postQris(items: List<OrderItemRequest>): QrisResult =
        caller.send(post(url("api/qris"), Parsers.qrisRequestJson(items).toString()), qrisClient) {
            Parsers.qrisResult(it, json)
        }

    suspend fun getReviewsByProduct(productId: String): List<ProductReview> =
        caller.send(get(url("api/reviews", mapOf("product_id" to productId)))) { Parsers.productReviews(it, json) }

    suspend fun getReviewsByOrder(orderId: String): List<OrderReview> =
        caller.send(get(url("api/reviews", mapOf("order_id" to orderId)))) { Parsers.orderReviews(it, json) }

    /** Kirim ulang untuk (pesanan, produk) yang sama = ubah ulasan. */
    suspend fun postReview(orderId: String, productId: String, rating: Int, comment: String?) {
        val body = Parsers.reviewRequestJson(orderId, productId, rating, comment).toString()
        caller.send(post(url("api/reviews"), body)) { }
    }

    /** Daftarkan token FCM + id pesanan aktif (menggantikan daftar lama). Daftar kosong = hapus token di server. */
    suspend fun postPushSubscribe(token: String, orderIds: List<String>) {
        val body = Parsers.pushSubscribeJson(token, orderIds).toString()
        caller.send(post(url("api/push-subscribe"), body)) { }
    }

    /** Kotak masuk notifikasi server (v25): pengumuman 30 hari + status pesanan milik [orderIds] (maks 20). */
    suspend fun getNotifications(orderIds: List<String>): InboxResponse {
        val ids = orderIds.filter { it.isNotBlank() }.distinct().take(MAX_INBOX_ORDERS)
        val query = if (ids.isEmpty()) emptyMap() else mapOf("orders" to ids.joinToString(","))
        return caller.send(get(url("api/notifications", query))) { Parsers.inbox(it, json) }
    }

    suspend fun realtimeConfig(): RealtimeConfig =
        caller.send(get(url("api/realtime-config"))) { Parsers.realtimeConfig(it, json) }

    companion object {
        const val MAX_INBOX_ORDERS = 20
    }
}
