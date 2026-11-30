package com.bnbcemilan.app.core

import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/** Teks waktu untuk notifikasi & kartu pesanan. Semua fungsi murni (jam dan zona bisa disuntik). */
object TimeText {
    private const val MINUTE = 60_000L
    private const val HOUR = 60 * MINUTE
    private const val DAY = 24 * HOUR

    /** "Baru saja", "5 menit lalu", "3 jam lalu", "Kemarin", "4 hari lalu", lalu tanggal pendek (\"30 Nov 2026\"). */
    fun relative(nowMs: Long, tsMs: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        if (tsMs <= 0L) return ""
        val diff = nowMs - tsMs
        return when {
            diff < MINUTE -> "Baru saja"
            diff < HOUR -> "${diff / MINUTE} menit lalu"
            diff < DAY -> "${diff / HOUR} jam lalu"
            diff < 2 * DAY -> "Kemarin"
            diff < 7 * DAY -> "${diff / DAY} hari lalu"
            else -> DateText.short(Instant.ofEpochMilli(tsMs).atZone(zone).toLocalDate())
        }
    }

    /** "30 Nov 2026 · 18.55". Kosong bila waktu tak diketahui. */
    fun dateTime(tsMs: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        if (tsMs <= 0L) return ""
        val z = Instant.ofEpochMilli(tsMs).atZone(zone)
        return DateText.short(z.toLocalDate()) + " \u00B7 " + String.format(Locale.ROOT, "%02d.%02d", z.hour, z.minute)
    }
}
