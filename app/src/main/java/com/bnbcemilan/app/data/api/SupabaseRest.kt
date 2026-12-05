package com.bnbcemilan.app.data.api

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** URL + anon key dari /api/realtime-config, diambil sekali lalu disimpan di memori. */
class RealtimeConfigCache(private val api: BnbApi) {
    private val mutex = Mutex()
    private var cached: RealtimeConfig? = null

    suspend fun get(): RealtimeConfig = mutex.withLock {
        cached ?: api.realtimeConfig().also { cached = it }
    }

    suspend fun invalidate() = mutex.withLock { cached = null }
}

/** Akses langsung ke Supabase REST (hanya RPC `get_orders_status`; tabel orders tertutup untuk anon). */
class SupabaseRest(
    private val client: OkHttpClient,
    private val configProvider: suspend () -> RealtimeConfig,
    private val json: Json = ApiJson.lenient,
) {
    private val caller = HttpCaller(client, json)
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    /** Maks 20 id per panggilan (aturan server). Daftar kosong -> tanpa panggilan. */
    suspend fun getOrdersStatus(ids: List<String>): List<OrderStatusRow> {
        val clean = ids.filter { it.isNotBlank() }.distinct().take(MAX_IDS)
        if (clean.isEmpty()) return emptyList()
        val cfg = configProvider()
        val url = (cfg.url.trim().trimEnd('/') + "/rest/v1/rpc/get_orders_status").toHttpUrl()
        val builder = Request.Builder()
            .url(url)
            .header("apikey", cfg.anonKey)
            .header("Accept", "application/json")
            .post(Parsers.ordersStatusRequestJson(clean).toString().toRequestBody(jsonType))
        // Kunci format JWT lama ("eyJ...") juga dikirim sebagai Bearer; kunci baru (sb_publishable_) tidak.
        if (cfg.anonKey.startsWith("eyJ")) builder.header("Authorization", "Bearer ${cfg.anonKey}")
        return caller.send(builder.build()) { Parsers.statusRows(it, json) }
    }

    /** RPC `cancel_order(p_id)`. Mengembalikan kode hasil ("ok", "expired", "final", "processed", "notfound"). */
    suspend fun cancelOrder(id: String): String? {
        val cfg = configProvider()
        val url = (cfg.url.trim().trimEnd('/') + "/rest/v1/rpc/cancel_order").toHttpUrl()
        val builder = Request.Builder()
            .url(url)
            .header("apikey", cfg.anonKey)
            .header("Accept", "application/json")
            .post(Parsers.cancelOrderRequestJson(id).toString().toRequestBody(jsonType))
        if (cfg.anonKey.startsWith("eyJ")) builder.header("Authorization", "Bearer ${cfg.anonKey}")
        return caller.send(builder.build()) { Parsers.cancelResult(it, json) }
    }

    companion object {
        const val MAX_IDS = 20
    }
}
