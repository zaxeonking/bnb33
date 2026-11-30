package com.bnbcemilan.app.ui.nav

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Aturan murni geser tab bar (port konstanta `app.js`). Semua satuan dalam dp (= "px" CSS di web),
 * kecepatan dalam dp per milidetik, supaya bisa diuji tanpa Compose.
 */
object TabDrag {
    /** Geser horizontal terkunci setelah jari bergeser sejauh ini (DRAG_LOCK). */
    const val LOCK_DP = 8f

    /** Geser minimal agar lontaran (flick) dihitung (FLICK_PX). */
    const val FLICK_DP = 20f

    /** Kecepatan minimal lontaran, dp/ms (FLICK_V). */
    const val FLICK_V = 0.5f

    /** Komit bila jari bergeser lebih dari 20% lebar layar (COMMIT). */
    const val COMMIT_FRACTION = 0.20f

    /** Lama animasi pindah tab, milidetik (ANIM_MS). */
    const val ANIM_MS = 340

    /** Posisi indikator saat jari menggeser: awal + selisih, ditahan di dalam bar. */
    fun clampBlob(startPx: Float, dx: Float, itemWidth: Float, count: Int): Float {
        val max = itemWidth * (count - 1).coerceAtLeast(0)
        return (startPx + dx).coerceIn(0f, max)
    }

    /** Indeks tab yang ikonnya sedang berada di bawah indikator. */
    fun tabAt(blobPx: Float, itemWidth: Float, count: Int): Int {
        if (itemWidth <= 0f || count <= 0) return 0
        return (blobPx / itemWidth).roundToInt().coerceIn(0, count - 1)
    }

    /** Seberapa dekat indikator ke tab [index]: 1 tepat di tengahnya, 0 sejauh satu tab atau lebih. */
    fun proximity(blobPx: Float, itemWidth: Float, index: Int): Float {
        if (itemWidth <= 0f) return 0f
        return (1f - abs(blobPx - index * itemWidth) / itemWidth).coerceIn(0f, 1f)
    }

    /** Lontaran: geser > 20dp dan lebih cepat dari 0,5dp/ms. */
    fun isFlick(dx: Float, velocity: Float): Boolean =
        abs(dx) > FLICK_DP && abs(velocity) > FLICK_V

    /** Jari cukup jauh bergeser (> 20% lebar layar) untuk berpindah tab. */
    fun isFarEnough(dx: Float, screenWidthDp: Float): Boolean =
        abs(dx) > COMMIT_FRACTION * screenWidthDp

    /**
     * Tab tujuan saat jari diangkat. Tanpa komit -> kembali ke tab awal. Dengan komit -> tab tempat
     * ikon berada; bila lontarannya pendek dan ikon masih di tab awal, pindah satu tab searah lontaran.
     * Boleh melompati lebih dari satu tab.
     */
    fun destination(
        startIndex: Int,
        blobPx: Float,
        dx: Float,
        velocity: Float,
        itemWidth: Float,
        screenWidthDp: Float,
        count: Int,
    ): Int {
        if (count <= 0) return 0
        val start = startIndex.coerceIn(0, count - 1)
        val flick = isFlick(dx, velocity)
        if (!isFarEnough(dx, screenWidthDp) && !flick) return start
        val under = tabAt(blobPx, itemWidth, count)
        if (under != start) return under
        if (flick) {
            val dir = if (dx > 0f) 1 else -1
            return (start + dir).coerceIn(0, count - 1)
        }
        return start
    }
}
