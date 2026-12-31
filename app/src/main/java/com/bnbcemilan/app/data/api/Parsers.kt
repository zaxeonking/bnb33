package com.bnbcemilan.app.data.api

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Parser murni untuk respons kecil + pembuat body permintaan. Semua bisa dites tanpa jaringan. */
object Parsers {

    private fun root(text: String, json: Json): JsonObject =
        json.parseToJsonElement(text) as? JsonObject ?: throw IllegalStateException("Bukan objek JSON")

    private fun JsonElement?.objects(): List<JsonObject> =
        (this as? JsonArray)?.mapNotNull { it as? JsonObject } ?: emptyList()

    fun orderResult(text: String, json: Json = ApiJson.lenient): OrderResult {
        val o = root(text, json)["order"] as? JsonObject ?: throw IllegalStateException("Respons tanpa order")
        val id = o["id"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: throw IllegalStateException("Order tanpa id")
        return OrderResult(
            id = id,
            total = o["total"].asLongOrNull() ?: 0L,
            paymentMethod = o["payment_method"].asStringOrNull(),
            paymentStatus = o["payment_status"].asStringOrNull(),
            cashReceived = o["cash_received"].asLongOrNull(),
            changeAmount = o["change_amount"].asLongOrNull(),
        )
    }

    fun productReviews(text: String, json: Json = ApiJson.lenient): List<ProductReview> =
        root(text, json)["reviews"].objects().mapNotNull { r ->
            val rating = r["rating"].asIntOrNull() ?: return@mapNotNull null
            ProductReview(rating, r["comment"].asStringOrNull()?.takeIf { it.isNotBlank() }, r["created_at"].asStringOrNull())
        }

    fun orderReviews(text: String, json: Json = ApiJson.lenient): List<OrderReview> =
        root(text, json)["reviews"].objects().mapNotNull { r ->
            val pid = r["product_id"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val rating = r["rating"].asIntOrNull() ?: return@mapNotNull null
            OrderReview(pid, rating, r["comment"].asStringOrNull()?.takeIf { it.isNotBlank() })
        }

    /** Menolak kunci rahasia (`sb_secret_`) seperti web. */
    fun realtimeConfig(text: String, json: Json = ApiJson.lenient): RealtimeConfig {
        val o = root(text, json)
        val url = o["url"].asStringOrNull()?.trim().orEmpty()
        val key = o["anonKey"].asStringOrNull()?.trim().orEmpty()
        if (url.isEmpty() || key.isEmpty()) throw IllegalStateException("Konfigurasi realtime kosong")
        if (key.startsWith("sb_secret_")) {
            throw ApiException("Konfigurasi realtime tidak valid.", 0, null, ApiException.Kind.SERVER)
        }
        return RealtimeConfig(url, key)
    }

    fun statusRows(text: String, json: Json = ApiJson.lenient): List<OrderStatusRow> =
        json.parseToJsonElement(text).objects().mapNotNull { r ->
            val id = r["id"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            // v28: `refund_state` ada di respons -> null berarti tidak ada refund (REFUND_NONE); kunci tidak ada -> tidak diketahui (null).
            val refund = if (r.containsKey("refund_state")) {
                r["refund_state"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: com.bnbcemilan.app.domain.StageRules.REFUND_NONE
            } else {
                null
            }
            OrderStatusRow(id, r["status"].asStringOrNull(), r["pickup_method"].asStringOrNull(), refund)
        }

    /** Respons GET /api/notifications (v25). Baris tak lengkap dilewati; bidang `items`/`orders` hilang = kosong. */
    fun inbox(text: String, json: Json = ApiJson.lenient): InboxResponse {
        val r = root(text, json)
        val items = r["items"].objects().mapNotNull { o ->
            val id = o["id"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            InboxItem(
                id = id,
                kind = if (o["kind"].asStringOrNull() == "info") "info" else "broadcast",
                title = o["title"].asStringOrNull().orEmpty(),
                body = o["body"].asStringOrNull().orEmpty(),
                createdAt = o["created_at"].asStringOrNull(),
            )
        }
        val orders = r["orders"].objects().mapNotNull { o ->
            val oid = o["order_id"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val stage = o["stage"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            InboxOrderItem(
                orderId = oid,
                stage = stage,
                title = o["title"].asStringOrNull().orEmpty(),
                body = o["body"].asStringOrNull().orEmpty(),
                createdAt = o["created_at"].asStringOrNull(),
            )
        }
        return InboxResponse(items, orders)
    }

    /** Body POST /api/orders. Bidang tak berlaku DIHILANGKAN (bukan null) sesuai kontrak. */
    fun qrisRequestJson(items: List<OrderItemRequest>): JsonObject = buildJsonObject {
        put("items", buildJsonArray {
            items.forEach { item ->
                add(buildJsonObject {
                    put("product_id", item.productId)
                    put("option_id", item.optionId)
                    put("quantity", item.quantity)
                })
            }
        })
    }

    fun qrisResult(body: String, json: Json = ApiJson.lenient): QrisResult {
        val obj = json.parseToJsonElement(body) as JsonObject
        return QrisResult(
            total = obj["total"].asStringOrNull()?.toLongOrNull() ?: error("total"),
            qris = obj["qris"].asStringOrNull().orEmpty(),
        )
    }

    fun orderRequestJson(o: OrderRequest): JsonObject = buildJsonObject {
        put("customer_name", o.customerName)
        put("class_code", o.classCode)
        put("pickup_method", o.pickupMethod)
        put("note", o.note)
        put("items", buildJsonArray {
            o.items.forEach { item ->
                add(buildJsonObject {
                    put("product_id", item.productId)
                    put("name", item.name)
                    put("variant", item.variant)
                    put("option_id", item.optionId)
                    put("quantity", item.quantity)
                    put("unit_price", item.unitPrice)
                    put("subtotal", item.subtotal)
                })
            }
        })
        put("subtotal", o.subtotal)
        put("total", o.total)
        // Anti-duplikat (v20): dihilangkan bila null supaya server lama/baru sama-sama aman.
        o.orderId?.let { put("order_id", it) }
        put("payment", buildJsonObject {
            when (val p = o.payment) {
                is PaymentRequest.Qris -> {
                    put("method", "QRIS")
                    put("proof", buildJsonObject { put("data", p.proofBase64) })
                }
                PaymentRequest.CashExact -> {
                    put("method", "Cash")
                    put("cash_mode", "exact")
                }
                is PaymentRequest.CashChange -> {
                    put("method", "Cash")
                    put("cash_mode", "change")
                    put("cash_received", p.received)
                }
            }
        })
    }

    fun reviewRequestJson(orderId: String, productId: String, rating: Int, comment: String?): JsonObject =
        buildJsonObject {
            put("order_id", orderId)
            put("product_id", productId)
            put("rating", rating)
            put("comment", comment?.trim()?.takeIf { it.isNotEmpty() })
        }

    fun pushSubscribeJson(token: String, orderIds: List<String>): JsonObject = buildJsonObject {
        put("token", token)
        put("order_ids", buildJsonArray { orderIds.forEach { add(JsonPrimitive(it)) } })
    }

    fun cancelOrderRequestJson(id: String): JsonObject = buildJsonObject { put("p_id", id) }

    /** RPC `cancel_order` mengembalikan string JSON: "ok" | "expired" | "final" | "processed" | "notfound". */
    fun cancelResult(text: String, json: Json = ApiJson.lenient): String? =
        json.parseToJsonElement(text).asStringOrNull()?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

    fun ordersStatusRequestJson(ids: List<String>): JsonObject = buildJsonObject {
        put("p_ids", buildJsonArray { ids.forEach { add(JsonPrimitive(it)) } })
    }

}
