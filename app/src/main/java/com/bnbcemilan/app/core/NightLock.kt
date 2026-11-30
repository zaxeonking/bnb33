package com.bnbcemilan.app.core

import java.time.Clock
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Locale

/**
 * Night Lock: pemesanan tutup 01.00-05.59 WIB, buka lagi 06.00 WIB.
 * Memakai zona tetap UTC+7 (WIB, tanpa DST), bukan zona jam perangkat.
 * [Clock] bisa disuntik supaya mudah dites.
 */
object NightLock {
    const val LOCK_FROM_HOUR = 1
    const val OPEN_AT_HOUR = 6
    val WIB: ZoneOffset = ZoneOffset.ofHours(7)

    private fun nowWib(clock: Clock): ZonedDateTime = ZonedDateTime.ofInstant(clock.instant(), WIB)

    fun isLocked(clock: Clock = Clock.systemUTC()): Boolean {
        val hour = nowWib(clock).hour
        return hour >= LOCK_FROM_HOUR && hour < OPEN_AT_HOUR
    }

    /** Sisa waktu (ms) sampai 06.00 WIB hari ini; 0 bila sudah lewat. */
    fun millisToOpen(clock: Clock = Clock.systemUTC()): Long {
        val now = nowWib(clock)
        val open = ZonedDateTime.of(now.toLocalDate(), LocalTime.of(OPEN_AT_HOUR, 0), WIB)
        return Duration.between(now, open).toMillis().coerceAtLeast(0L)
    }

    /** 18_000_000 ms -> "05:00:00" (dibulatkan ke atas ke detik penuh). */
    fun countdownText(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L) + 999L) / 1000L
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return String.format(Locale.ROOT, "%02d:%02d:%02d", h, m, s)
    }
}
