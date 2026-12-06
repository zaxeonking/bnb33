package com.bnbcemilan.app.ui.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Aturan animasi "+N" ke keranjang. */
class CartAddFxTest {
    @Test
    fun slotsCycleTopRightLeft() {
        assertEquals(listOf(0, 1, 2, 0, 1), (0..4).map { CartFxRules.slotFor(it) })
        val (topX, topY) = CartFxRules.SLOTS[0]
        assertEquals(0f, topX, 0f)
        assertTrue(topY < 0f)
        assertTrue(CartFxRules.SLOTS[1].first > 0f)   // kanan
        assertTrue(CartFxRules.SLOTS[2].first < 0f)   // kiri
    }

    @Test
    fun onlyIncreasesAnimate() {
        assertEquals(1, CartFxRules.delta(2, 3))
        assertTrue(CartFxRules.delta(3, 2) < 0)
        assertEquals(0, CartFxRules.delta(3, 3))
    }

    @Test
    fun summaryNeedsAtLeastTwoTaps() {
        assertFalse(CartFxRules.showsSummary(0))
        assertFalse(CartFxRules.showsSummary(1))
        assertTrue(CartFxRules.showsSummary(2))
    }

    @Test
    fun frameStartsHiddenAndEndsInsideCart() {
        for (big in listOf(false, true)) {
            val start = CartFxRules.frame(0f, big, reduced = false)
            assertEquals(0f, start.alpha, 0f)
            assertEquals(0f, start.move, 0f)
            val end = CartFxRules.frame(1f, big, reduced = false)
            assertEquals(1f, end.move, 1e-4f)
            assertEquals(0f, end.alpha, 1e-4f)
            // Di tengah animasi teks terlihat penuh dan masih di titik awal.
            val hold = CartFxRules.frame(0.4f, big, reduced = false)
            assertEquals(1f, hold.alpha, 0f)
            assertEquals(0f, hold.move, 0f)
        }
    }

    @Test
    fun reducedMotionNeverMoves() {
        for (i in 0..10) {
            val f = CartFxRules.frame(i / 10f, big = false, reduced = true)
            assertEquals(0f, f.move, 0f)
            assertEquals(1f, f.scale, 0f)
            assertTrue(f.alpha in 0f..1f)
        }
    }

    @Test
    fun outFrameLeavesCartAndFadesAtSlot() {
        val start = CartFxRules.frameOut(0f, reduced = false)
        assertEquals(1f, start.move, 1e-4f)   // mulai di pusat keranjang
        assertEquals(0f, start.alpha, 0f)
        val mid = CartFxRules.frameOut(0.3f, reduced = false)
        assertTrue(mid.alpha > 0.9f && mid.move < 1f && mid.move > 0f)
        val end = CartFxRules.frameOut(1f, reduced = false)
        assertEquals(0f, end.move, 1e-4f)     // berakhir di titik awal "+N"
        assertEquals(0f, end.alpha, 1e-4f)
        assertEquals(0f, CartFxRules.frameOut(0.5f, reduced = true).move, 0f)
    }
}
