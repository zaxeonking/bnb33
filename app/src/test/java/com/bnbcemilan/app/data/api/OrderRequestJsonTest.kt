package com.bnbcemilan.app.data.api

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderRequestJsonTest {
    private fun order(payment: PaymentRequest, note: String? = null) = OrderRequest(
        customerName = "Budi",
        classCode = "X-E4",
        pickupMethod = "Ambil sendiri",
        note = note,
        items = listOf(
            OrderItemRequest("ayam", "Ayam", "Paha", "paha", 2, 10_000L, 20_000L),
            OrderItemRequest("kerupuk", "Krupuk", null, null, 1, 3_000L, 3_000L),
        ),
        subtotal = 23_000L,
        total = 23_000L,
        payment = payment,
    )

    @Test
    fun bidangUtama_dan_item() {
        val o: JsonObject = Parsers.orderRequestJson(order(PaymentRequest.CashExact, "pedas"))
        assertEquals("Budi", o["customer_name"]!!.jsonPrimitive.content)
        assertEquals("X-E4", o["class_code"]!!.jsonPrimitive.content)
        assertEquals("Ambil sendiri", o["pickup_method"]!!.jsonPrimitive.content)
        assertEquals("pedas", o["note"]!!.jsonPrimitive.content)
        assertEquals(23_000L, o["subtotal"]!!.jsonPrimitive.long)
        assertEquals(23_000L, o["total"]!!.jsonPrimitive.long)

        val items = o["items"]!!.jsonArray
        assertEquals(2, items.size)
        val a = items[0].jsonObject
        assertEquals("ayam", a["product_id"]!!.jsonPrimitive.content)
        assertEquals("Paha", a["variant"]!!.jsonPrimitive.content)
        assertEquals("paha", a["option_id"]!!.jsonPrimitive.content)
        assertEquals(2, a["quantity"]!!.jsonPrimitive.int)
        assertEquals(10_000L, a["unit_price"]!!.jsonPrimitive.long)
        assertEquals(20_000L, a["subtotal"]!!.jsonPrimitive.long)
        val b = items[1].jsonObject
        assertEquals(JsonNull, b["variant"])
        assertEquals(JsonNull, b["option_id"])
    }

    @Test
    fun orderId_dikirimBilaAda_dihilangkanBilaNull() {
        val id = "3f2a9c1e-5b7d-4c11-9a2e-0d4f6b8a1c22"
        val withId = Parsers.orderRequestJson(order(PaymentRequest.CashExact).copy(orderId = id))
        assertEquals(id, withId["order_id"]!!.jsonPrimitive.content)
        assertFalse(Parsers.orderRequestJson(order(PaymentRequest.CashExact)).containsKey("order_id"))
    }

    @Test
    fun catatanKosong_menjadiNull() {
        assertEquals(JsonNull, Parsers.orderRequestJson(order(PaymentRequest.CashExact, null))["note"])
    }

    @Test
    fun qris_punyaProof_tanpaFieldCash() {
        val p = Parsers.orderRequestJson(order(PaymentRequest.Qris("BASE64DATA")))["payment"]!!.jsonObject
        assertEquals("QRIS", p["method"]!!.jsonPrimitive.content)
        assertEquals("BASE64DATA", p["proof"]!!.jsonObject["data"]!!.jsonPrimitive.content)
        assertFalse(p.containsKey("cash_mode"))
        assertFalse(p.containsKey("cash_received"))
    }

    @Test
    fun cashPas_tanpaCashReceived() {
        val p = Parsers.orderRequestJson(order(PaymentRequest.CashExact))["payment"]!!.jsonObject
        assertEquals("Cash", p["method"]!!.jsonPrimitive.content)
        assertEquals("exact", p["cash_mode"]!!.jsonPrimitive.content)
        assertFalse(p.containsKey("cash_received"))
        assertFalse(p.containsKey("proof"))
    }

    @Test
    fun cashKembali_denganNominal() {
        val p = Parsers.orderRequestJson(order(PaymentRequest.CashChange(50_000L)))["payment"]!!.jsonObject
        assertEquals("change", p["cash_mode"]!!.jsonPrimitive.content)
        assertEquals(50_000L, p["cash_received"]!!.jsonPrimitive.long)
    }

    @Test
    fun ulasan_dan_statusRequest() {
        val r = Parsers.reviewRequestJson("o1", "p1", 5, "  enak  ")
        assertEquals("enak", r["comment"]!!.jsonPrimitive.content)
        assertEquals(5, r["rating"]!!.jsonPrimitive.int)
        assertEquals(JsonNull, Parsers.reviewRequestJson("o1", "p1", 4, "   ")["comment"])

        val s = Parsers.ordersStatusRequestJson(listOf("a", "b"))
        assertEquals(2, s["p_ids"]!!.jsonArray.size)
        assertTrue(s.toString().contains("\"p_ids\""))
    }
}
