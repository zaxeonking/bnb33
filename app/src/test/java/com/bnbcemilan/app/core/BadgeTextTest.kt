package com.bnbcemilan.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BadgeTextTest {
    @Test fun nolDanNegatifTersembunyi() {
        assertNull(BadgeText.of(0))
        assertNull(BadgeText.of(-3))
    }

    @Test fun angkaBiasa() {
        assertEquals("1", BadgeText.of(1))
        assertEquals("99", BadgeText.of(99))
    }

    @Test fun lebihDari99() {
        assertEquals("99+", BadgeText.of(100))
        assertEquals("99+", BadgeText.of(1234))
    }
}
