package com.bnbcemilan.app.ui.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassRulesTest {
    @Test fun blurHanyaMulaiAndroid12() {
        assertFalse(GlassRules.supportsBlur(23))
        assertFalse(GlassRules.supportsBlur(28))
        assertFalse(GlassRules.supportsBlur(30))
        assertTrue(GlassRules.supportsBlur(31))
        assertTrue(GlassRules.supportsBlur(36))
    }

    @Test fun latarKacaMengikutiWeb() {
        val blur = GlassRules.tint(true)
        assertEquals(0.90f, blur.top, 0.0001f)
        assertEquals(0.86f, blur.bottom, 0.0001f)
        // makin ke bawah sedikit lebih bening
        assertTrue(blur.top > blur.bottom)
    }

    @Test fun cadanganTanpaBlurHampirPekatDanDatar() {
        val flat = GlassRules.tint(false)
        assertEquals(0.96f, flat.top, 0.0001f)
        assertEquals(flat.top, flat.bottom, 0.0001f)
        // tanpa blur harus lebih pekat dari versi blur supaya isi di belakang tak mengganggu
        assertTrue(flat.bottom > GlassRules.tint(true).top)
    }

    @Test fun ruangTepiBlurTigaSigma() {
        assertEquals(0, GlassRules.edgePadPx(0f))
        assertEquals(0, GlassRules.edgePadPx(-4f))
        assertEquals(60, GlassRules.edgePadPx(20f))
        assertEquals(61, GlassRules.edgePadPx(20.2f))
    }

    @Test fun garisGradasiMeniruCss() {
        // 90deg = ke kanan: dari tepi kiri ke tepi kanan lewat tengah
        val right = GlassRules.sheenLine(100f, 40f, 90f)
        assertEquals(0f, right.x0, 0.001f)
        assertEquals(20f, right.y0, 0.001f)
        assertEquals(100f, right.x1, 0.001f)
        assertEquals(20f, right.y1, 0.001f)

        // 180deg = ke bawah
        val down = GlassRules.sheenLine(100f, 40f, 180f)
        assertEquals(50f, down.x0, 0.001f)
        assertEquals(0f, down.y0, 0.001f)
        assertEquals(50f, down.x1, 0.001f)
        assertEquals(40f, down.y1, 0.001f)

        // 0deg = ke atas
        val up = GlassRules.sheenLine(100f, 40f, 0f)
        assertEquals(40f, up.y0, 0.001f)
        assertEquals(0f, up.y1, 0.001f)
    }

    @Test fun garisPantulanTabBarArahKananBawahDanDiTengah() {
        val w = 456f
        val h = 64f
        val l = GlassRules.sheenLine(w, h)
        assertTrue(l.x1 > l.x0)
        assertTrue(l.y1 > l.y0)
        // berpusat di tengah kotak
        assertEquals(w / 2f, (l.x0 + l.x1) / 2f, 0.01f)
        assertEquals(h / 2f, (l.y0 + l.y1) / 2f, 0.01f)
        // panjang = |w sin a| + |h cos a| (a = 118deg)
        val len = Math.hypot((l.x1 - l.x0).toDouble(), (l.y1 - l.y0).toDouble())
        val rad = Math.toRadians(118.0)
        val expected = Math.abs(w * Math.sin(rad)) + Math.abs(h * Math.cos(rad))
        assertEquals(expected, len, 0.05)
    }

    @Test fun gelembungTumbuhDariEnamPuluhPersen() {
        assertEquals(0.6f, GlassRules.bubbleScale(0f), 0.0001f)
        assertEquals(1f, GlassRules.bubbleScale(1f), 0.0001f)
        assertEquals(0.6f, GlassRules.bubbleScale(-2f), 0.0001f)
        assertEquals(1f, GlassRules.bubbleScale(3f), 0.0001f)
    }
}
