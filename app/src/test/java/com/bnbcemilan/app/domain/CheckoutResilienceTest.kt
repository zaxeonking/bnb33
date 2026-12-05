package com.bnbcemilan.app.domain

import com.bnbcemilan.app.data.api.ApiException
import com.bnbcemilan.app.data.api.OrderItemRequest
import com.bnbcemilan.app.data.api.OrderRequest
import com.bnbcemilan.app.data.api.PaymentRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Anti-duplikat pesanan, pesan galat koneksi/429, dan catatan refund QRIS (v20). */
class CheckoutResilienceTest {
    private fun request(qty: Int = 1, payment: PaymentRequest = PaymentRequest.CashExact) = OrderRequest(
        customerName = "Budi",
        classCode = "X-E4",
        pickupMethod = "Ambil sendiri",
        note = null,
        items = listOf(OrderItemRequest("ayam", "Ayam", null, null, qty, 10_000L, 10_000L * qty)),
        subtotal = 10_000L * qty,
        total = 10_000L * qty,
        payment = payment,
    )

    private fun ids(vararg v: String): () -> String {
        var i = 0
        return { v[i++] }
    }

    @Test
    fun pendingFor_pertama_membuatIdBaru() {
        val p = Checkout.pendingFor(null, request(), ids("id-1"))
        assertEquals("id-1", p.id)
        assertNull(p.request.orderId)
    }

    @Test
    fun pendingFor_isiSama_memakaiIdLama() {
        val first = Checkout.pendingFor(null, request(), ids("id-1"))
        val again = Checkout.pendingFor(first, request(), ids("id-2"))
        assertSame(first, again)
        assertEquals("id-1", again.id)
    }

    @Test
    fun pendingFor_isiBerubah_membuatIdBaru() {
        val first = Checkout.pendingFor(null, request(qty = 1), ids("id-1"))
        assertEquals("id-2", Checkout.pendingFor(first, request(qty = 2), ids("id-2")).id)
        assertEquals("id-3", Checkout.pendingFor(first, request(payment = PaymentRequest.CashChange(50_000L)), ids("id-3")).id)
    }

    @Test
    fun pendingFor_abaikanOrderIdPadaPembanding() {
        val first = Checkout.pendingFor(null, request(), ids("id-1"))
        val again = Checkout.pendingFor(first, request().copy(orderId = "apa-saja"), ids("id-2"))
        assertEquals("id-1", again.id)
    }

    @Test
    fun pendingFor_idBawaanBerbentukUuid() {
        val id = Checkout.pendingFor(null, request()).id
        assertTrue(Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$").matches(id))
        assertNotEquals(id, Checkout.pendingFor(null, request()).id)
    }

    @Test
    fun koneksiPutus_pesanKhusus() {
        val net = ApiException("Periksa koneksi", 0, null, ApiException.Kind.NETWORK)
        val slow = ApiException("Lama", 0, null, ApiException.Kind.TIMEOUT)
        assertEquals(Checkout.MSG_OFFLINE, Checkout.failureMessage(net))
        assertEquals(Checkout.MSG_OFFLINE, Checkout.failureMessage(slow))
        assertTrue(Checkout.MSG_OFFLINE.contains("tidak akan tercatat dua kali"))
    }

    @Test
    fun galatServer_memakaiPesanServer() {
        val e = ApiException("Kelas tidak valid.", 400, null, ApiException.Kind.SERVER)
        assertEquals("Kelas tidak valid.", Checkout.failureMessage(e))
        assertEquals(Checkout.TOAST_MS, Checkout.failureToastMs(e))
    }

    @Test
    fun rateLimited_toastLebihLama() {
        val byCode = ApiException("Terlalu banyak", 429, Checkout.CODE_RATE_LIMITED, ApiException.Kind.SERVER)
        val byStatus = ApiException("Terlalu banyak", 429, null, ApiException.Kind.SERVER)
        assertTrue(Checkout.isRateLimited(byCode))
        assertTrue(Checkout.isRateLimited(byStatus))
        assertEquals(6_500L, Checkout.failureToastMs(byCode))
        assertEquals("Terlalu banyak", Checkout.failureMessage(byCode))
        assertFalse(Checkout.isRateLimited(ApiException("x", 400, null, ApiException.Kind.SERVER)))
    }

    @Test
    fun tahapDibatalkan_dikenali_dantidakAktif() {
        assertEquals(Stage.CANCELLED, StageRules.stageOf("Dibatalkan"))
        assertEquals(Stage.CANCELLED, StageRules.stageOf("cancelled"))
        assertEquals("Dibatalkan", StageRules.stageLabel(Stage.CANCELLED, null, "Dibatalkan"))
        assertFalse(StageRules.isActive(Stage.CANCELLED, 0L, 1L))
        assertEquals(-1, OrderView.stepIndex(Stage.CANCELLED))
    }

    @Test
    fun canCancel_hanyaMenungguDanKurang3Jam() {
        val now = 10L * 3600 * 1000
        assertTrue(StageRules.canCancel(Stage.PENDING, now - 2 * 3600 * 1000L, now))
        assertFalse(StageRules.canCancel(Stage.PENDING, now - StageRules.CANCEL_MS, now))
        assertFalse(StageRules.canCancel(Stage.PROCESSING, now, now))
        assertFalse(StageRules.canCancel(Stage.CANCELLED, now, now))
        assertFalse(StageRules.canCancel(null, now, now))
    }

    @Test
    fun pesanBatal() {
        assertEquals(StageRules.MSG_CANCELLED_QRIS, StageRules.cancelSuccessMessage("QRIS"))
        assertEquals(StageRules.MSG_CANCELLED, StageRules.cancelSuccessMessage("Cash"))
        assertEquals("Pesanan sudah diproses dan tidak bisa dibatalkan.", StageRules.cancelFailureMessage("processed"))
        assertEquals(StageRules.MSG_CANCEL_FAILED, StageRules.cancelFailureMessage("aneh"))
    }

    @Test
    fun hasilCancelRpc_stringJson() {
        assertEquals("ok", com.bnbcemilan.app.data.api.Parsers.cancelResult("\"ok\""))
        assertEquals("expired", com.bnbcemilan.app.data.api.Parsers.cancelResult(" \"Expired\" "))
        assertEquals("p1", com.bnbcemilan.app.data.api.Parsers.cancelOrderRequestJson("p1")["p_id"].toString().trim('"'))
    }

    @Test
    fun catatanRefund_hanyaQrisDibatalkan() {
        assertEquals(StageRules.REFUND_NOTE, StageRules.refundNote("QRIS", "Dibatalkan"))
        assertEquals(StageRules.REFUND_NOTE, StageRules.refundNote("QRIS", "cancelled"))
        assertNull(StageRules.refundNote("Cash", "Dibatalkan"))
        assertNull(StageRules.refundNote(null, "Dibatalkan"))
        assertNull(StageRules.refundNote("QRIS", "Diproses"))
        assertNull(StageRules.refundNote("QRIS", null))
    }

    @Test
    fun pesanRefundWhatsApp_memuatIdDanTotal() {
        val msg = StageRules.refundMessage("3f2a9c1e-1111-4222-8333-444455556666", 16_000L)
        assertEquals(
            "Halo Admin BnB Cemilan, saya ingin mengajukan pengembalian dana.\n" +
                "Pesanan: #3F2A9C\nTotal: Rp16.000\nPembayaran: QRIS (pesanan dibatalkan)",
            msg,
        )
    }
}
