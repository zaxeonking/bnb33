package com.bnbcemilan.app.domain

import com.bnbcemilan.app.data.api.OrderStatusRow
import com.bnbcemilan.app.data.repo.StatusLogic
import com.bnbcemilan.app.data.store.StoredOrder
import com.bnbcemilan.app.push.PushLogic
import com.bnbcemilan.app.push.PushPayload
import com.bnbcemilan.app.push.RatingReminderRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Push pembatalan oleh penjual, pembayaran ditolak, dan pengingat menilai 24 jam. */
class ExtraNotifTest {
    private val oid = "3f2a9c1e-1111-4222-8333-444455556666"
    private val hour = 3600_000L

    private fun order(stage: Stage = Stage.PENDING, payment: String? = "QRIS", status: String = "Baru") =
        StoredOrder(id = oid, name = "Budi", payment = payment, status = status, stage = stage)

    @Test
    fun adminCancelPushNotifiesAndCancels() {
        val p = PushPayload.parse(mapOf("orderId" to oid, "stage" to "CANCELLED", "status" to "Dibatalkan"))!!
        assertFalse(p.refunded)
        val plan = PushLogic.plan(listOf(order(Stage.PROCESSING)), emptyList(), p, 1L)!!
        assertEquals(Stage.CANCELLED, plan.orders[0].stage)
        assertEquals(listOf("$oid:CANCELLED"), plan.notifs.map { it.id })
        assertEquals("Pesananmu sudah dibatalkan. Hubungi penjual untuk pengembalian dana.", plan.notifs[0].body)
        // Sudah dibatalkan di HP ini (mis. pelanggan sendiri): push susulan diabaikan.
        assertNull(PushLogic.plan(listOf(order(Stage.CANCELLED, status = "Dibatalkan")), emptyList(), p, 2L))
    }

    @Test
    fun cancelCopyForCashHasNoRefundHint() {
        assertEquals("Pesananmu sudah dibatalkan.", StageRules.copyFor(Stage.CANCELLED, null, "Cash")!!.body)
        assertEquals("Pesananmu sudah dibatalkan.", StageRules.copyFor(Stage.CANCELLED, null)!!.body)
    }

    @Test
    fun paymentRejectedPushIsNotificationOnly() {
        val p = PushPayload.parse(mapOf("orderId" to oid, "stage" to "PAYMENT_REJECTED"))!!
        assertTrue(p.paymentRejected)
        val orders = listOf(order())
        val plan = PushLogic.plan(orders, emptyList(), p, 1L)!!
        assertEquals(orders, plan.orders)   // pesanan tidak berubah
        assertEquals("Pembayaran Ditolak", plan.notifs[0].title)
        assertEquals("$oid:PAYMENT_REJECTED", plan.notifs[0].id)
        assertNull(PushLogic.plan(orders, plan.notifs, p, 2L))   // tidak dobel
        assertNull(PushLogic.plan(emptyList(), emptyList(), p, 1L))   // pesanan bukan milik HP ini
    }

    @Test
    fun completedAtIsRecordedOnceWhenOrderBecomesCompleted() {
        val row = OrderStatusRow(oid, "Selesai", null)
        val first = StatusLogic.apply(listOf(order(Stage.READY)), listOf(row), emptyList(), 1000L).orders[0]
        assertEquals(1000L, first.completedAt)
        val again = StatusLogic.apply(listOf(first), listOf(row), emptyList(), 9000L).orders[0]
        assertEquals(1000L, again.completedAt)   // tidak digeser sinkron berikutnya
    }

    @Test
    fun ratingReminderRules() {
        val done = order(Stage.COMPLETED, status = "Selesai").copy(completedAt = 1_000L)
        assertEquals(1_000L + 24 * hour, RatingReminderRules.dueAt(done))
        assertEquals(24 * hour, RatingReminderRules.delayMs(done, 1_000L))
        assertEquals(0L, RatingReminderRules.delayMs(done, 1_000L + 30 * hour))   // sudah lewat: segera
        // Hanya sekali: setelah ditandai, tidak dijadwalkan lagi (biarkan saja bila tetap belum dinilai).
        assertNull(RatingReminderRules.dueAt(done.copy(rateReminded = true)))
        // Pesanan lama tanpa waktu selesai / belum selesai / dibatalkan: tanpa pengingat.
        assertNull(RatingReminderRules.dueAt(done.copy(completedAt = 0L)))
        assertNull(RatingReminderRules.dueAt(order(Stage.READY)))
        assertNull(RatingReminderRules.dueAt(order(Stage.CANCELLED, status = "Dibatalkan")))
        // Terlambat > 3 hari (HP lama mati): dilewati.
        assertTrue(RatingReminderRules.tooLate(done, 1_000L + 24 * hour + 73 * hour))
        assertFalse(RatingReminderRules.tooLate(done, 1_000L + 24 * hour + 71 * hour))
    }

    @Test
    fun rateReminderNotifUsesFixedId() {
        val n = StatusLogic.rateReminderNotif(order(Stage.COMPLETED, status = "Selesai"), 5L)
        assertEquals("$oid:RATE_REMINDER", n.id)
        assertNotNull(n.body.takeIf { it.contains(StageRules.shortId(oid)) })
    }
}
