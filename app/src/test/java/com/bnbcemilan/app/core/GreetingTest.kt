package com.bnbcemilan.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class GreetingTest {
    @Test fun batasPagiSiangSoreMalam() {
        assertEquals("pagi", Greeting.part(0))
        assertEquals("pagi", Greeting.part(10))
        assertEquals("siang", Greeting.part(11))
        assertEquals("siang", Greeting.part(14))
        assertEquals("sore", Greeting.part(15))
        assertEquals("sore", Greeting.part(17))
        assertEquals("malam", Greeting.part(18))
        assertEquals("malam", Greeting.part(23))
    }

    @Test fun teksLengkap() {
        assertEquals("Selamat pagi, Sobat Cemilan! \uD83D\uDC4B", Greeting.text(8))
    }
}
