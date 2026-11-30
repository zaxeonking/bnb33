package com.bnbcemilan.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {
    @Test
    fun formatRp_memakaiTitikRibuan() {
        assertEquals("Rp0", Money.formatRp(0L))
        assertEquals("Rp500", Money.formatRp(500L))
        assertEquals("Rp1.000", Money.formatRp(1_000L))
        assertEquals("Rp12.000", Money.formatRp(12_000L))
        assertEquals("Rp100.000", Money.formatRp(100_000L))
        assertEquals("Rp1.234.567", Money.formatRp(1_234_567L))
    }

    @Test
    fun formatRp_negatifSamaDenganWeb() {
        assertEquals("Rp-1.000", Money.formatRp(-1_000L))
    }

    @Test
    fun soldCount_persingkatMulaiSeribu() {
        assertEquals("0", Money.soldCount(0L))
        assertEquals("125", Money.soldCount(125L))
        assertEquals("999", Money.soldCount(999L))
        assertEquals("1RB+", Money.soldCount(1_000L))
        assertEquals("1RB+", Money.soldCount(1_999L))
        assertEquals("10RB+", Money.soldCount(10_500L))
    }

    @Test
    fun soldText_menambahKataTerjual() {
        assertEquals("125 terjual", Money.soldText(125L))
        assertEquals("1RB+ terjual", Money.soldText(1_500L))
    }
}
