package com.bnbcemilan.app.domain

import com.bnbcemilan.app.data.api.OrderStatusRow
import com.bnbcemilan.app.data.api.Parsers
import com.bnbcemilan.app.data.repo.StatusLogic
import com.bnbcemilan.app.data.store.OrderRules
import com.bnbcemilan.app.data.store.StoredOrder
import com.bnbcemilan.app.push.PushLogic
import com.bnbcemilan.app.push.PushPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Progres refund QRIS di halaman Pesanan (web v28). */
class RefundProgressTest {
    private val day = 24L * 3600 * 1000

    private fun cancelledQris(refund: String? = null, createdAt: Long = 0L) = StoredOrder(
        id = "o1", payment = "QRIS", status = "Dibatalkan", stage = Stage.CANCELLED, createdAt = createdAt, refund = refund,
    )

    @Test
    fun refundStateParsing() {
        val rows = Parsers.statusRows(
            """[{"id":"a","status":"Dibatalkan","pickup_method":"Ambil sendiri","refund_state":"Sudah Direfund"},
                {"id":"b","status":"Dibatalkan","pickup_method":"Diantar","refund_state":null},
                {"id":"c","status":"Baru","pickup_method":"Diantar"}]""",
        )
        assertEquals(StageRules.REFUND_DONE, rows[0].refund)
        assertEquals(StageRules.REFUND_NONE, rows[1].refund)   // server memastikan tidak ada refund
        assertNull(rows[2].refund)                              // SQL 11 belum dijalankan: tidak diketahui
    }

    @Test
    fun qrisCancelShowsRefundProgressUnlessServerSaysNone() {
        assertTrue(StageRules.isQrisCancel("QRIS", "Dibatalkan", null))
        assertTrue(StageRules.isQrisCancel("QRIS", "Dibatalkan", StageRules.REFUND_NEEDED))
        assertFalse(StageRules.isQrisCancel("QRIS", "Dibatalkan", StageRules.REFUND_NONE))
        assertFalse(StageRules.isQrisCancel("Cash", "Dibatalkan", null))
        // Metode bayar tak tercatat di HP: server yang menentukan (hanya QRIS yang punya status refund).
        assertFalse(StageRules.isQrisCancel(null, "Dibatalkan", null))
        assertTrue(StageRules.isQrisCancel(null, "Dibatalkan", StageRules.REFUND_NEEDED))
        assertTrue(StageRules.isQrisCancel(null, "Dibatalkan", StageRules.REFUND_DONE))
        assertFalse(StageRules.isQrisCancel("QRIS", "Diproses", null))
    }

    @Test
    fun notesAndSteps() {
        assertEquals(StageRules.REFUND_NOTE, StageRules.refundNote("QRIS", "Dibatalkan", StageRules.REFUND_NEEDED))
        assertEquals(StageRules.REFUND_DONE_NOTE, StageRules.refundNote("QRIS", "Dibatalkan", StageRules.REFUND_DONE))
        assertNull(StageRules.refundNote("QRIS", "Dibatalkan", StageRules.REFUND_NONE))
        assertEquals(listOf("Pesanan", "Dibatalkan", "Refund", "Selesai"), OrderView.REFUND_STEPS)
        assertEquals("Refund", OrderView.REFUND_STEPS[OrderView.REFUND_PENDING_INDEX])
    }

    @Test
    fun applyKeepsRefundWhenServerDoesNotSendIt() {
        val o = cancelledQris(refund = StageRules.REFUND_NEEDED)
        val kept = StatusLogic.apply(listOf(o), listOf(OrderStatusRow("o1", "Dibatalkan", null)), emptyList(), 1L).orders[0]
        assertEquals(StageRules.REFUND_NEEDED, kept.refund)
        val done = StatusLogic.apply(
            listOf(o), listOf(OrderStatusRow("o1", "Dibatalkan", null, StageRules.REFUND_DONE)), emptyList(), 1L,
        ).orders[0]
        assertEquals(StageRules.REFUND_DONE, done.refund)
    }

    @Test
    fun watchedIncludesPendingRefundForThirtyDays() {
        val now = 20 * day
        assertTrue(OrderRules.watched(listOf(cancelledQris(createdAt = now - 10 * day)), now).isNotEmpty())
        assertTrue(OrderRules.watched(listOf(cancelledQris(StageRules.REFUND_NEEDED, now - 29 * day)), now).isNotEmpty())
        assertTrue(OrderRules.watched(listOf(cancelledQris(createdAt = now - 31 * day)), now + 12 * day).isEmpty())
        assertTrue(OrderRules.watched(listOf(cancelledQris(StageRules.REFUND_DONE, now)), now).isEmpty())
        // "none" yang basi untuk pesanan tercatat QRIS tetap dicek ulang (maks. 30 hari), lalu berhenti.
        assertTrue(OrderRules.watched(listOf(cancelledQris(StageRules.REFUND_NONE, now)), now).isNotEmpty())
        assertTrue(OrderRules.watched(listOf(cancelledQris(StageRules.REFUND_NONE, now - 31 * day)), now).isEmpty())
    }

    @Test
    fun staleNoneIsCorrectedWhenServerNowSaysRefundNeeded() {
        val stale = cancelledQris(StageRules.REFUND_NONE, 1L)
        val fixed = StatusLogic.apply(
            listOf(stale), listOf(OrderStatusRow(stale.id, "Dibatalkan", null, StageRules.REFUND_NEEDED)), emptyList(), 2L,
        ).orders[0]
        assertEquals(StageRules.REFUND_NEEDED, fixed.refund)
        assertTrue(StageRules.isQrisCancel(fixed.payment, fixed.status, fixed.refund))
    }

    @Test
    fun cancelledOrderWithUnknownPaymentAsksServerOnce() {
        val now = 5 * day
        val unknown = StoredOrder(id = "o2", payment = null, status = "Dibatalkan", stage = Stage.CANCELLED, createdAt = now, refund = null)
        assertTrue(OrderRules.watched(listOf(unknown), now).isNotEmpty())
        assertTrue(OrderRules.watched(listOf(unknown.copy(refund = StageRules.REFUND_NONE)), now).isEmpty())
        assertTrue(OrderRules.watched(listOf(unknown.copy(payment = "Cash")), now).isEmpty())
    }

    private val oid = "3f2a9c1e-1111-4222-8333-444455556666"

    @Test
    fun syncCreatesOneRefundNotifWhenAdminMarksRefunded() {
        val o = cancelledQris(refund = StageRules.REFUND_NEEDED).copy(id = oid)
        val row = OrderStatusRow(oid, "Dibatalkan", null, StageRules.REFUND_DONE)
        val plan = StatusLogic.apply(listOf(o), listOf(row), emptyList(), 5L)
        assertEquals(listOf("$oid:REFUNDED"), plan.notifs.map { it.id })
        assertEquals("Refund Selesai", plan.notifs[0].title)
        // Sudah ada notifikasinya (mis. dari push): tidak dobel.
        val again = StatusLogic.apply(listOf(o), listOf(row), plan.notifs, 6L)
        assertTrue(again.notifs.isEmpty())
        // Refund sudah tercatat selesai di pesanan: tidak ada notifikasi lagi.
        assertTrue(StatusLogic.apply(plan.orders, listOf(row), emptyList(), 7L).notifs.isEmpty())
    }

    @Test
    fun refundPushParsesAndAppliesWithoutChangingStage() {
        val p = PushPayload.parse(mapOf("orderId" to oid, "stage" to "REFUNDED", "status" to "x"))
        assertTrue(p != null && p.refunded)
        val o = cancelledQris(refund = StageRules.REFUND_NEEDED).copy(id = oid)
        val plan = PushLogic.plan(listOf(o), emptyList(), p!!, 9L)!!
        assertEquals(Stage.CANCELLED, plan.orders[0].stage)
        assertEquals(StageRules.REFUND_DONE, plan.orders[0].refund)
        assertEquals(listOf("$oid:REFUNDED"), plan.notifs.map { it.id })
        // Push kedua (webhook terkirim ulang): diabaikan.
        assertNull(PushLogic.plan(plan.orders, plan.notifs, p, 10L))
        // Pesanan tidak ada di HP ini: diabaikan.
        assertNull(PushLogic.plan(emptyList(), emptyList(), p, 9L))
    }
}
