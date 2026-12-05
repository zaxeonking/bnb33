package com.bnbcemilan.app.data.store

import com.bnbcemilan.app.core.StoreConfig
import com.bnbcemilan.app.data.api.InboxItem
import com.bnbcemilan.app.data.api.InboxOrderItem
import com.bnbcemilan.app.data.api.InboxResponse
import com.bnbcemilan.app.data.api.Parsers
import com.bnbcemilan.app.data.repo.InboxLogic
import com.bnbcemilan.app.push.BroadcastPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Riwayat notifikasi server (web v25): parsing, pemetaan, penggabungan, dan pesan push pengumuman. */
class InboxTest {
    private val oid = "3f2a9c1e-1111-4222-8333-444455556666"

    private fun bc(id: String, ts: Long) =
        StoredNotif(id = "bc:$id", kind = "broadcast", title = "T$id", body = "B", ts = ts)

    @Test
    fun parseInbox_itemsDanOrders_barisTakLengkapDilewati() {
        val json = """
            {"items":[{"id":"a1","kind":"info","title":"Libur","body":"Tutup","created_at":"2026-12-05T10:00:00+00:00"},
                      {"kind":"info","title":"tanpa id"}],
             "orders":[{"order_id":"$oid","stage":"READY","title":"Siap","body":"x","created_at":"2026-12-05T10:00:00+00:00"},
                       {"order_id":"$oid","title":"tanpa tahap"}]}
        """.trimIndent()
        val r = Parsers.inbox(json)
        assertEquals(1, r.items.size)
        assertEquals("info", r.items[0].kind)
        assertEquals(1, r.orders.size)
        assertEquals("READY", r.orders[0].stage)
    }

    @Test
    fun parseInbox_kindTakDikenalJadiBroadcast_dan_bidangHilangKosong() {
        val r = Parsers.inbox("""{"items":[{"id":"a","kind":"zzz","title":"t","body":"b"}]}""")
        assertEquals("broadcast", r.items[0].kind)
        assertTrue(r.orders.isEmpty())
        assertTrue(Parsers.inbox("""{"items":[],"orders":[],"unavailable":true}""").items.isEmpty())
    }

    @Test
    fun toNotifs_idPengumumanDanPesanan_namaDariPesananLokal() {
        val resp = InboxResponse(
            items = listOf(InboxItem("a1", "info", "J".repeat(120), "B", "2026-12-05T10:00:00.123456+00:00")),
            orders = listOf(InboxOrderItem(oid.uppercase(), "READY", "Siap", "x", null)),
        )
        val order = StoredOrder(id = oid, name = "Budi")
        val out = InboxLogic.toNotifs(resp, listOf(order), nowMs = 5L)
        assertEquals("bc:a1", out[0].id)
        assertEquals(InboxLogic.MAX_TITLE, out[0].title.length)
        assertTrue(out[0].isAnnouncement)
        assertEquals(1_796_464_800_123L, out[0].ts)
        assertEquals("$oid:READY", out[1].id)
        assertEquals("Budi", out[1].name)
        assertEquals(5L, out[1].ts)   // tanpa created_at: pakai jam sekarang
        assertFalse(out[1].isAnnouncement)
    }

    @Test
    fun merge_riwayatSebelumSince_sudahDibaca_sisanyaBelumDibaca() {
        val r = NotifRules.mergeInbox(emptyList(), listOf(bc("old", 100), bc("new", 300)), since = 200)
        assertEquals(2, r.added)
        assertEquals(1, r.fresh)
        assertEquals("Tnew", r.freshTitle)
        assertEquals(listOf("bc:new", "bc:old"), r.list.map { it.id })
        assertTrue(r.list.first { it.id == "bc:old" }.read)
        assertFalse(r.list.first { it.id == "bc:new" }.read)
    }

    @Test
    fun merge_idSudahAdaAtauSudahDihapus_diabaikan() {
        val have = listOf(bc("a", 10).copy(read = true))
        val r = NotifRules.mergeInbox(have, listOf(bc("a", 10), bc("b", 20), bc("c", 30)), since = 0, dismissed = setOf("bc:b"))
        assertEquals(1, r.added)
        assertEquals(listOf("bc:c", "bc:a"), r.list.map { it.id })
        // Tanpa perubahan: daftar yang sama dikembalikan.
        val again = NotifRules.mergeInbox(r.list, listOf(bc("c", 30)), since = 0)
        assertEquals(0, again.added)
        assertEquals(r.list, again.list)
    }

    @Test
    fun merge_daftarPenuh_tidakMemuatUlangYangSudahTerpangkas() {
        val full = (1..StoreConfig.MAX_NOTIFS).map { bc("n$it", 1_000L + it) }
        val r = NotifRules.mergeInbox(full, listOf(bc("lama", 500), bc("baru", 5_000)), since = 0)
        assertEquals(1, r.added)
        assertEquals(StoreConfig.MAX_NOTIFS, r.list.size)
        assertEquals("bc:baru", r.list.first().id)
        assertTrue(r.list.none { it.id == "bc:lama" })
    }

    @Test
    fun broadcastPayload_valid_dan_tidakValid() {
        val id = "9d3f7c1e-1111-4222-8333-444455556666"
        val p = BroadcastPayload.parse(mapOf("type" to "broadcast", "kind" to "info", "notification_id" to id), " Libur ", "Tutup besok")
        assertEquals("info", p?.kind)
        assertEquals("Libur", p?.title)
        assertEquals(id, p?.notificationId)
        // tanpa notification_id, bukan broadcast, atau tanpa judul/isi -> null
        assertNull(BroadcastPayload.parse(mapOf("type" to "broadcast"), "t", "b"))
        assertNull(BroadcastPayload.parse(mapOf("type" to "x", "notification_id" to id), "t", "b"))
        assertNull(BroadcastPayload.parse(mapOf("type" to "broadcast", "notification_id" to id), null, "b"))
        assertEquals("broadcast", BroadcastPayload.parse(mapOf("type" to "broadcast", "notification_id" to id), "t", "b")?.kind)
    }

    @Test
    fun storedNotifLama_tanpaKind_tetapTerbaca() {
        val old = """[{"id":"o1:PENDING","orderId":"o1","stage":"PENDING","title":"t","body":"b"}]"""
        val list = com.bnbcemilan.app.data.api.ApiJson.store.decodeFromString(
            kotlinx.serialization.builtins.ListSerializer(StoredNotif.serializer()),
            old,
        )
        assertEquals("", list[0].kind)
        assertFalse(list[0].isAnnouncement)
    }
}
