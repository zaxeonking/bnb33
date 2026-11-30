package com.bnbcemilan.app.core

import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightLockTest {
    private fun at(utc: String): Clock = Clock.fixed(Instant.parse(utc), ZoneOffset.UTC)

    // WIB = UTC+7. Contoh: 17:59Z = 00:59 WIB (hari berikutnya).
    @Test
    fun jam0059Wib_belumTerkunci() {
        assertFalse(NightLock.isLocked(at("2026-11-30T17:59:00Z")))
    }

    @Test
    fun jam0100Wib_terkunci() {
        assertTrue(NightLock.isLocked(at("2026-11-30T18:00:00Z")))
    }

    @Test
    fun jam0559Wib_masihTerkunci() {
        assertTrue(NightLock.isLocked(at("2026-11-30T22:59:59Z")))
    }

    @Test
    fun jam0600Wib_buka() {
        assertFalse(NightLock.isLocked(at("2026-11-30T23:00:00Z")))
    }

    @Test
    fun siangHari_buka() {
        assertFalse(NightLock.isLocked(at("2026-11-30T05:00:00Z"))) // 12:00 WIB
    }

    @Test
    fun zonaPerangkatTidakMempengaruhi() {
        val instant = Instant.parse("2026-11-30T18:30:00Z") // 01:30 WIB
        assertTrue(NightLock.isLocked(Clock.fixed(instant, ZoneOffset.UTC)))
        assertTrue(NightLock.isLocked(Clock.fixed(instant, ZoneOffset.ofHours(-8))))
        assertTrue(NightLock.isLocked(Clock.fixed(instant, ZoneOffset.ofHours(9))))
    }

    @Test
    fun millisToOpen_dariJam0100Wib_limaJam() {
        assertEquals(5L * 3600 * 1000, NightLock.millisToOpen(at("2026-11-30T18:00:00Z")))
    }

    @Test
    fun millisToOpen_tigaPuluhDetikSebelumBuka() {
        assertEquals(30_000L, NightLock.millisToOpen(at("2026-11-30T22:59:30Z")))
    }

    @Test
    fun millisToOpen_nolBilaSudahBuka() {
        assertEquals(0L, NightLock.millisToOpen(at("2026-11-30T05:00:00Z")))
        assertEquals(0L, NightLock.millisToOpen(at("2026-11-30T23:00:00Z")))
    }

    @Test
    fun countdownText_format() {
        assertEquals("05:00:00", NightLock.countdownText(18_000_000L))
        assertEquals("00:00:30", NightLock.countdownText(30_000L))
        assertEquals("00:00:00", NightLock.countdownText(0L))
        assertEquals("00:00:01", NightLock.countdownText(1L))
        assertEquals("00:00:00", NightLock.countdownText(-5L))
    }
}
