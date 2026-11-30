package com.bnbcemilan.app.core

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

/** Tanggal ulasan seperti toLocaleDateString('id-ID', {day:'numeric', month:'short', year:'numeric'}): "30 Nov 2026". */
object DateText {
    private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

    fun short(date: LocalDate): String = "${date.dayOfMonth} ${MONTHS[date.monthValue - 1]} ${date.year}"

    /** ISO dari Supabase ("2026-11-30T10:00:00.123+00:00" / "...Z" / "2026-11-30"). "" bila tak terbaca. */
    fun shortFromIso(iso: String?, zone: ZoneId = ZoneId.systemDefault()): String {
        val s = iso?.trim().orEmpty()
        if (s.isEmpty()) return ""
        return try {
            short(OffsetDateTime.parse(s).atZoneSameInstant(zone).toLocalDate())
        } catch (e: DateTimeParseException) {
            try {
                short(Instant.parse(s).atZone(zone).toLocalDate())
            } catch (e2: DateTimeParseException) {
                try {
                    short(LocalDate.parse(s.take(10)))
                } catch (e3: DateTimeParseException) {
                    ""
                }
            }
        }
    }
}
