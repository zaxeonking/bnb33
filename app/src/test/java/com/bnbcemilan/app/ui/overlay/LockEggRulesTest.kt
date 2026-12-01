package com.bnbcemilan.app.ui.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockEggRulesTest {
    @Test
    fun ketukPertama_mulaiDariSatu() {
        assertEquals(1, LockEggRules.nextCount(0, 0L, 1000L))
    }

    @Test
    fun ketukBeruntun_bertambah() {
        assertEquals(4, LockEggRules.nextCount(3, 1000L, 1500L))
    }

    @Test
    fun jedaTerlalu_lama_mulaiUlang() {
        assertEquals(1, LockEggRules.nextCount(6, 1000L, 1000L + LockEggRules.GAP_MS + 1))
    }

    @Test
    fun gravitasiBiasa_bukanGoyangan() {
        assertFalse(LockEggRules.isShake(0f, 0f, 9.8f))
    }

    @Test
    fun goyanganKeras_terdeteksi() {
        assertTrue(LockEggRules.isShake(20f, 10f, 5f))
    }
}
