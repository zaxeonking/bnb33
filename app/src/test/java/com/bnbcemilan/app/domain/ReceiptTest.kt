package com.bnbcemilan.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptTest {
    private val c = TestData.catalog

    private fun lines(): List<com.bnbcemilan.app.domain.model.CartLine> {
        var e = emptyList<com.bnbcemilan.app.domain.model.CartEntry>()
        e = CartRules.add(c, e, "ayam", "paha")!!
        e = CartRules.add(c, e, "ayam", "paha")!!
        return CartRules.lines(c, e)
    }

    @Test
    fun struk_qris_formatPersisWeb() {
        val text = Receipt.build(
            name = "Budi", kelas = "X-E4", pickup = "Diantar", note = "",
            lines = lines(), total = 20_000L, payment = PaymentSummary.Qris,
        )
        val expected = listOf(
            "*PESANAN BnB CEMILAN*",
            "",
            "Nama Pemesan: Budi",
            "Kelas: X-E4",
            "Pengambilan: Diantar",
            "Catatan: -",
            "",
            "*DAFTAR PESANAN*",
            "",
            "1. Ayam",
            "   Variasi: Paha",
            "   Jumlah: 2",
            "   Harga: Rp10.000",
            "   Subtotal: Rp20.000",
            "",
            "Total Pembayaran: Rp20.000",
            "Pembayaran: QRIS (bukti sudah diunggah, menunggu verifikasi)",
            "",
            "Terima kasih telah memesan di BnB Cemilan!",
        ).joinToString("\n")
        assertEquals(expected, text)
    }

    @Test
    fun struk_tanpaVariasi_memakaiStrip_dan_teksDipangkas() {
        var e = emptyList<com.bnbcemilan.app.domain.model.CartEntry>()
        e = CartRules.add(c, e, "kerupuk", null)!!
        val text = Receipt.build(
            name = "  Siti ", kelas = " XI-F2 ", pickup = "Ambil sendiri", note = "  pedas ",
            lines = CartRules.lines(c, e), total = 3_000L, payment = PaymentSummary.CashExact,
        )
        assertTrue(text.contains("Nama Pemesan: Siti\n"))
        assertTrue(text.contains("Kelas: XI-F2\n"))
        assertTrue(text.contains("Pengambilan: Ambil sendiri\n"))
        assertTrue(text.contains("Catatan: pedas\n"))
        assertTrue(text.contains("1. Krupuk\n   Variasi: -\n"))
        assertTrue(text.contains("Pembayaran: Cash — Uang pas\n"))
    }

    @Test
    fun barisPembayaran() {
        assertEquals("", Receipt.paymentLine(null))
        assertEquals(
            "Pembayaran: Cash — Uang diberikan Rp50.000, kembalian Rp30.000",
            Receipt.paymentLine(PaymentSummary.CashChange(50_000L, 30_000L)),
        )
    }

    @Test
    fun tanpaInfoPembayaran_tidakAdaBarisBayar() {
        val text = Receipt.build("A", "X-E1", "Diantar", "", lines(), 20_000L, null)
        assertTrue(text.contains("Total Pembayaran: Rp20.000\n\nTerima kasih telah memesan di BnB Cemilan!"))
    }

    @Test
    fun encodeUriComponent_samaDenganJavaScript() {
        assertEquals("a%20b", Receipt.encodeUriComponent("a b"))
        assertEquals("*PESANAN", Receipt.encodeUriComponent("*PESANAN"))
        assertEquals("%0A", Receipt.encodeUriComponent("\n"))
        assertEquals("Rp10.000", Receipt.encodeUriComponent("Rp10.000"))
        assertEquals("%E2%80%94", Receipt.encodeUriComponent("—"))
        assertEquals("%C3%A9", Receipt.encodeUriComponent("é"))
        assertEquals("%F0%9F%98%80", Receipt.encodeUriComponent("😀"))
        assertEquals("a%26b%3Dc", Receipt.encodeUriComponent("a&b=c"))
        assertEquals("-_.!~*'()", Receipt.encodeUriComponent("-_.!~*'()"))
    }

    @Test
    fun whatsappUrl() {
        val url = Receipt.whatsappUrl("Halo dunia")
        assertEquals("https://wa.me/6287722011556?text=Halo%20dunia", url)
    }
}
