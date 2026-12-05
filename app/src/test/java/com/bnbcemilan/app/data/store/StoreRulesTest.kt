package com.bnbcemilan.app.data.store

import com.bnbcemilan.app.core.StoreConfig
import com.bnbcemilan.app.data.api.ApiJson
import com.bnbcemilan.app.domain.Stage
import kotlinx.serialization.builtins.ListSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreRulesTest {
    private fun order(id: String, createdAt: Long = 0L, stage: Stage? = null) =
        StoredOrder(id = id, name = "A", pickup = "Diantar", total = 1_000L, createdAt = createdAt, stage = stage)

    private fun notif(id: String, read: Boolean = false) =
        StoredNotif(id = id, orderId = id.substringBefore(':'), stage = "PENDING", title = "t", body = "b", read = read)

    @Test
    fun pesananBaru_didepan_statusAwalBaru() {
        val list = OrderRules.add(listOf(order("a")), order("b"))
        assertEquals(listOf("b", "a"), list.map { it.id })
        assertEquals(Stage.PENDING, list[0].stage)
        assertEquals("Baru", list[0].status)
    }

    @Test
    fun pesanan_maks20_dan_idSamaDiganti() {
        var list = emptyList<StoredOrder>()
        for (i in 1..25) list = OrderRules.add(list, order("o$i"))
        assertEquals(StoreConfig.MAX_ORDERS, list.size)
        assertEquals("o25", list.first().id)
        list = OrderRules.add(list, order("o10"))
        assertEquals(StoreConfig.MAX_ORDERS, list.size)
        assertEquals(1, list.count { it.id == "o10" })
        assertEquals("o10", list.first().id)
    }

    @Test
    fun pesananAktif_belumSelesai_dan_kurangDariDuaHari() {
        val now = 10L * StoreConfig.ACTIVE_MS
        val list = listOf(
            order("baru", createdAt = now - 1_000L, stage = Stage.PENDING),
            order("selesai", createdAt = now - 1_000L, stage = Stage.COMPLETED),
            order("lama", createdAt = now - StoreConfig.ACTIVE_MS - 1, stage = Stage.PROCESSING),
            order("tanpaTahap", createdAt = now - 5_000L, stage = null),
        )
        assertEquals(listOf("baru", "tanpaTahap"), OrderRules.active(list, now).map { it.id })
    }

    @Test
    fun replace_hanyaMenggantiIdYangSama() {
        val list = listOf(order("a"), order("b"))
        val out = OrderRules.replace(list, order("b").copy(status = "Diproses"))
        assertEquals("Baru", out[0].status)
        assertEquals("Diproses", out[1].status)
    }

    @Test
    fun notif_antiDuplikat() {
        val once = NotifRules.push(emptyList(), notif("o1:PENDING"))
        val twice = NotifRules.push(once, notif("o1:PENDING"))
        assertEquals(1, twice.size)
        assertEquals(2, NotifRules.push(twice, notif("o1:PROCESSING")).size)
    }

    @Test
    fun notif_maksSeratus_terbaruDidepan() {
        var list = emptyList<StoredNotif>()
        for (i in 1..120) list = NotifRules.push(list, notif("o$i:PENDING"))
        assertEquals(StoreConfig.MAX_NOTIFS, list.size)
        assertEquals("o120:PENDING", list.first().id)
    }

    @Test
    fun notif_tandaiDibaca() {
        var list = listOf(notif("a:PENDING"), notif("b:PENDING"), notif("c:PENDING", read = true))
        assertEquals(2, NotifRules.unreadCount(list))
        list = NotifRules.markRead(list, "a:PENDING")
        assertEquals(1, NotifRules.unreadCount(list))
        list = NotifRules.markAllRead(list)
        assertEquals(0, NotifRules.unreadCount(list))
        assertTrue(list.all { it.read })
    }

    @Test
    fun jsonLokal_bolakBalik_dan_toleranDataLama() {
        val ser = ListSerializer(StoredOrder.serializer())
        val original = listOf(order("a", createdAt = 123L, stage = Stage.READY))
        val text = ApiJson.store.encodeToString(ser, original)
        assertEquals(original, ApiJson.store.decodeFromString(ser, text))

        // tahap tak dikenal / field baru tidak membuat gagal
        val old = """[{"id":"x","stage":"ENTAH","fieldBaru":1}]"""
        val parsed = ApiJson.store.decodeFromString(ser, old)
        assertEquals("x", parsed[0].id)
        assertFalse(parsed[0].stage != null)
    }

    @Test
    fun keranjangTersimpan_bolakBalik() {
        val ser = ListSerializer(StoredCartEntry.serializer())
        val list = listOf(StoredCartEntry("ayam:paha", "ayam", "paha", 2), StoredCartEntry("k:-", "k", null, 1))
        assertEquals(list, ApiJson.store.decodeFromString(ser, ApiJson.store.encodeToString(ser, list)))
    }
}
