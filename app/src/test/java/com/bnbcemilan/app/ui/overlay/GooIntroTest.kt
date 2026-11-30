package com.bnbcemilan.app.ui.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GooIntroTest {
    private val r = 20f
    private val start = 120f

    @Test fun urutanTahapBerurutan() {
        assertTrue(GooIntro.approachEnd > 0f)
        assertTrue(GooIntro.neckEnd > GooIntro.approachEnd)
        assertTrue(GooIntro.pulseEnd > GooIntro.neckEnd)
        assertTrue(GooIntro.pulseEnd < 1f)
        assertEquals(1640, GooIntro.TOTAL_MS)
    }

    @Test fun jarakAwalDanAkhir() {
        assertEquals(start, GooIntro.halfGap(0f, start, r), 0.001f)
        assertEquals(1.6f * r, GooIntro.halfGap(GooIntro.approachEnd, start, r), 0.01f)
        assertEquals(0f, GooIntro.halfGap(GooIntro.neckEnd, start, r), 0.001f)
        assertEquals(0f, GooIntro.halfGap(1f, start, r), 0.001f)
    }

    @Test fun jarakTidakPernahBertambah() {
        var prev = Float.MAX_VALUE
        var p = 0f
        while (p <= 1f) {
            val g = GooIntro.halfGap(p, start, r)
            assertTrue("p=$p gap=$g prev=$prev", g <= prev + 0.001f)
            prev = g
            p += 0.01f
        }
    }

    @Test fun kekuatanJembatan() {
        assertEquals(0f, GooIntro.bridgeStrength(3.2f * r, r), 0.001f)
        assertEquals(0f, GooIntro.bridgeStrength(5f * r, r), 0.001f)
        assertEquals(1f, GooIntro.bridgeStrength(1f * r, r), 0.001f)
        assertEquals(1f, GooIntro.bridgeStrength(0f, r), 0.001f)
        assertEquals(0.5f, GooIntro.bridgeStrength(2.1f * r, r), 0.001f)
    }

    @Test fun jembatanTanpaKekuatanAtauTerlaluDekatTidakDigambar() {
        assertNull(GooIntro.bridge(0f, 100f, r, 0f))
        assertNull(GooIntro.bridge(50f, 50f, r, 1f))
    }

    @Test fun bentukJembatanPenuh() {
        val b = GooIntro.bridge(0f, 20f, r, 1f)
        assertNotNull(b)
        b!!
        assertEquals(0.85f * r, b.attach, 0.001f)
        // kekuatan penuh: pinggang setinggi titik tempel -> kontrol sama dengan tempel
        assertEquals(b.attach, b.control, 0.001f)
        assertTrue(b.startX > 0f && b.startX <= r)
    }

    @Test fun lehernyaTipisSaatBaruTersambung() {
        val b = GooIntro.bridge(0f, 70f, r, 0.1f)!!
        val waist = (b.attach + b.control) / 2f
        assertTrue(waist > 0f)
        assertTrue(waist < 0.2f * r)
    }

    @Test fun denyutBerawalDanBerakhirNol() {
        assertEquals(0f, GooIntro.squash(GooIntro.neckEnd), 0.001f)
        assertEquals(0f, GooIntro.squash(GooIntro.pulseEnd), 0.001f)
        val mid = (GooIntro.neckEnd + GooIntro.pulseEnd) / 2f
        assertTrue(GooIntro.squash(mid) > 0.15f)
    }

    @Test fun ungkapLogo() {
        assertEquals(0f, GooIntro.reveal(GooIntro.pulseEnd), 0.001f)
        assertEquals(1f, GooIntro.reveal(1f), 0.001f)
        assertEquals(1f, GooIntro.blobScale(0f), 0.001f)
        assertEquals(1f, GooIntro.blobAlpha(0f), 0.001f)
        assertEquals(0f, GooIntro.blobAlpha(1f), 0.001f)
        assertEquals(0f, GooIntro.logoAlpha(0f), 0.001f)
        assertEquals(1f, GooIntro.logoAlpha(1f), 0.001f)
        assertEquals(0.8f, GooIntro.logoScale(0f), 0.001f)
        assertEquals(1f, GooIntro.logoScale(1f), 0.001f)
    }

    @Test fun titikMunculPerlahan() {
        assertEquals(0f, GooIntro.dotsIn(0f), 0.001f)
        assertEquals(1f, GooIntro.dotsIn(0.06f), 0.001f)
        assertEquals(1f, GooIntro.dotsIn(0.5f), 0.001f)
    }
}
