package com.bnbcemilan.app.core

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class DateTextTest {
    private val wib = ZoneId.of("Asia/Jakarta")

    @Test fun short_indonesianMonths() {
        assertEquals("30 Nov 2026", DateText.short(LocalDate.of(2026, 11, 30)))
        assertEquals("1 Agu 2026", DateText.short(LocalDate.of(2026, 8, 1)))
        assertEquals("5 Mei 2026", DateText.short(LocalDate.of(2026, 5, 5)))
        assertEquals("9 Des 2025", DateText.short(LocalDate.of(2025, 12, 9)))
    }

    @Test fun fromIso_convertsToZone() {
        // 20:00 UTC = 03:00 WIB keesokan harinya
        assertEquals("1 Des 2026", DateText.shortFromIso("2026-11-30T20:00:00.123+00:00", wib))
        assertEquals("1 Des 2026", DateText.shortFromIso("2026-11-30T20:00:00Z", wib))
        assertEquals("30 Nov 2026", DateText.shortFromIso("2026-11-30T10:00:00+00:00", wib))
    }

    @Test fun fromIso_dateOnly_andGarbage() {
        assertEquals("30 Nov 2026", DateText.shortFromIso("2026-11-30", wib))
        assertEquals("", DateText.shortFromIso("bukan tanggal", wib))
        assertEquals("", DateText.shortFromIso(null, wib))
        assertEquals("", DateText.shortFromIso("  ", wib))
    }
}
