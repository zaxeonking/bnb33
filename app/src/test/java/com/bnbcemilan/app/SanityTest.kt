package com.bnbcemilan.app

import org.junit.Assert.assertEquals
import org.junit.Test

/** Bukti jalur tes unit hidup di CI. Tes sungguhan mulai Fase 2. */
class SanityTest {
    @Test
    fun satuTambahSatuAdalahDua() {
        assertEquals(2, 1 + 1)
    }
}
