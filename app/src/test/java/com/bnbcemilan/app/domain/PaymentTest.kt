package com.bnbcemilan.app.domain

import com.bnbcemilan.app.domain.Payment.CashMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentTest {
    @Test
    fun quickAmounts_hanyaYangLebihBesarDariTotal_maks4() {
        assertEquals(listOf(20_000L, 50_000L, 100_000L, 150_000L), Payment.quickAmounts(16_000L))
        assertEquals(listOf(5_000L, 10_000L, 20_000L, 50_000L), Payment.quickAmounts(4_000L))
        assertEquals(listOf(10_000L, 20_000L, 50_000L, 100_000L), Payment.quickAmounts(5_000L))
        assertEquals(listOf(200_000L), Payment.quickAmounts(150_000L))
        assertEquals(emptyList<Long>(), Payment.quickAmounts(200_000L))
    }

    @Test
    fun cashCalc_uangPas() {
        val r = Payment.cashCalc(16_000L, CashMode.EXACT, null)
        assertTrue(r.ok)
        assertEquals(16_000L, r.received)
        assertEquals(0L, r.change)
        assertEquals("", r.error)
    }

    @Test
    fun cashCalc_belumPilihMode() {
        val r = Payment.cashCalc(16_000L, null, null)
        assertFalse(r.ok)
        assertEquals("Pilih Uang Pas atau Uang Kembali.", r.error)
    }

    @Test
    fun cashCalc_nominalKosongAtauNol() {
        val msg = "Pilih atau isi nominal uang yang akan Anda berikan."
        assertEquals(msg, Payment.cashCalc(16_000L, CashMode.CHANGE, null).error)
        assertEquals(msg, Payment.cashCalc(16_000L, CashMode.CHANGE, 0L).error)
        assertEquals(msg, Payment.cashCalc(16_000L, CashMode.CHANGE, -5L).error)
    }

    @Test
    fun cashCalc_terlaluBesar() {
        val r = Payment.cashCalc(16_000L, CashMode.CHANGE, 10_000_001L)
        assertFalse(r.ok)
        assertEquals("Nominal terlalu besar.", r.error)
        assertTrue(Payment.cashCalc(16_000L, CashMode.CHANGE, 10_000_000L).ok)
    }

    @Test
    fun cashCalc_kurangDariTotal() {
        val r = Payment.cashCalc(60_000L, CashMode.CHANGE, 50_000L)
        assertFalse(r.ok)
        assertEquals("Nominal kurang Rp10.000 dari total pesanan.", r.error)
    }

    @Test
    fun cashCalc_pasDanKembalian() {
        val pas = Payment.cashCalc(50_000L, CashMode.CHANGE, 50_000L)
        assertTrue(pas.ok)
        assertEquals(0L, pas.change)
        val kembali = Payment.cashCalc(16_000L, CashMode.CHANGE, 50_000L)
        assertTrue(kembali.ok)
        assertEquals(50_000L, kembali.received)
        assertEquals(34_000L, kembali.change)
    }

    @Test
    fun parseMoney_hanyaAmbilDigit() {
        assertEquals(50_000L, Payment.parseMoney("50.000"))
        assertEquals(50_000L, Payment.parseMoney("Rp 50000"))
        assertEquals(7L, Payment.parseMoney("0007"))
        assertNull(Payment.parseMoney("abc"))
        assertNull(Payment.parseMoney(""))
        assertNull(Payment.parseMoney(null))
    }

    @Test
    fun parseMoney_maks9Digit() {
        assertEquals(123_456_789L, Payment.parseMoney("12345678901"))
    }
}
