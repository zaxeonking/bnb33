package com.bnbcemilan.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KelasTest {
    @Test
    fun daftarResmi_21Kelas() {
        assertEquals(21, Kelas.RESMI.size)
        assertTrue(Kelas.RESMI.all { Kelas.isValid(it) })
        assertTrue(Kelas.RESMI.all { it.length <= Kelas.MAX_LENGTH })
    }

    @Test
    fun validator_menolakYangBukanResmi() {
        assertFalse(Kelas.isValid("X-E9"))
        assertFalse(Kelas.isValid("XE4"))
        assertFalse(Kelas.isValid("x-e4"))
        assertFalse(Kelas.isValid("XI-F7"))
        assertFalse(Kelas.isValid("XII-F8"))
        assertFalse(Kelas.isValid(""))
    }

    @Test
    fun format_tandaHubungOtomatis() {
        assertEquals("X", Kelas.format("X"))
        assertEquals("X-E", Kelas.format("XE"))
        assertEquals("X-E4", Kelas.format("XE4"))
        assertEquals("XI", Kelas.format("XI"))
        assertEquals("XI-F1", Kelas.format("XIF1"))
        assertEquals("XII", Kelas.format("XII"))
        assertEquals("XII-F7", Kelas.format("XIIF7"))
    }

    @Test
    fun press_mengetikKelasLengkap() {
        var v = ""
        v = Kelas.press(v, "X"); assertEquals("X", v)
        v = Kelas.press(v, "E"); assertEquals("X-E", v)
        v = Kelas.press(v, "4"); assertEquals("X-E4", v)
        assertTrue(Kelas.isValid(v))
    }

    @Test
    fun press_semuaKelasResmiBisaDiketik() {
        for (kelas in Kelas.RESMI) {
            var v = ""
            for (ch in Kelas.raw(kelas)) v = Kelas.press(v, ch.toString())
            assertEquals(kelas, v)
        }
    }

    @Test
    fun press_tombolTakMungkinDiabaikan() {
        assertEquals("", Kelas.press("", "E"))
        assertEquals("", Kelas.press("", "1"))
        assertEquals("X-E4", Kelas.press("X-E4", "5"))
        assertEquals("X-E", Kelas.press("X-E", "9"))
        assertEquals("X", Kelas.press("X", "F"))
        assertEquals("XI-F6", Kelas.press("XI-F6", "7"))
    }

    @Test
    fun tombolAktif_berdasarkanAwalanYangMasihMungkin() {
        assertTrue(Kelas.isKeyEnabled("", "X"))
        assertFalse(Kelas.isKeyEnabled("", "I"))
        assertFalse(Kelas.isKeyEnabled("", "E"))
        assertFalse(Kelas.isKeyEnabled("", "1"))

        assertTrue(Kelas.isKeyEnabled("X", "I"))
        assertTrue(Kelas.isKeyEnabled("X", "E"))
        assertFalse(Kelas.isKeyEnabled("X", "F"))
        assertFalse(Kelas.isKeyEnabled("X", "1"))

        assertTrue(Kelas.isKeyEnabled("XI", "F"))
        assertTrue(Kelas.isKeyEnabled("XI", "I"))
        assertFalse(Kelas.isKeyEnabled("XI", "E"))

        assertTrue(Kelas.isKeyEnabled("XII", "F"))
        assertFalse(Kelas.isKeyEnabled("XII", "I"))

        for (d in 1..8) assertTrue(Kelas.isKeyEnabled("X-E", d.toString()))
        for (d in 1..6) assertTrue(Kelas.isKeyEnabled("XI-F", d.toString()))
        assertFalse(Kelas.isKeyEnabled("XI-F", "7"))
        for (d in 1..7) assertTrue(Kelas.isKeyEnabled("XII-F", d.toString()))
        assertFalse(Kelas.isKeyEnabled("XII-F", "8"))
    }

    @Test
    fun tombolHapus() {
        assertFalse(Kelas.isDeleteEnabled(""))
        assertTrue(Kelas.isDeleteEnabled("X"))
        assertEquals("X-E", Kelas.delete("X-E4"))
        assertEquals("X", Kelas.delete("X-E"))
        assertEquals("", Kelas.delete("X"))
        assertEquals("", Kelas.delete(""))
        assertEquals("XII-F", Kelas.delete("XII-F7"))
    }

    @Test
    fun pesanError() {
        assertNull(Kelas.errorFor("X-E4"))
        assertEquals("Kelas wajib diisi.", Kelas.errorFor(""))
        assertEquals("Kelas wajib diisi.", Kelas.errorFor("   "))
        assertEquals(
            "Kelas tidak ditemukan. Silakan periksa kembali penulisan kelas Anda.",
            Kelas.errorFor("X-E"),
        )
        assertEquals(Kelas.ERR_NOT_FOUND, Kelas.errorFor("XII-F8"))
    }
}
