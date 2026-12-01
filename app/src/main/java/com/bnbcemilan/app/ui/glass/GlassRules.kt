package com.bnbcemilan.app.ui.glass

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/**
 * Aturan murni efek kaca (Fase 9). Angka mengikuti `css/liquid.css` bagian `.tabbar`:
 * versi web `blur(20px) saturate(170%)`, di Android dibuat lebih pekat (blur 28, latar 0,90 -> 0,86) supaya isi di belakang tak terbaca, dan cadangan datar 0,96 bila blur tak ada.
 * Tanpa Compose, jadi bisa diuji.
 */
internal object GlassRules {
    /** Blur lapisan (RenderEffect) baru ada di Android 12 (API 31). */
    const val MIN_BLUR_SDK = 31

    /** Sigma blur dalam dp (CSS: blur(20px)). */
    const val BLUR_RADIUS_DP = 28f

    /** Saturasi warna latar yang diburamkan (CSS: saturate(170%)). */
    const val SATURATION = 1.15f

    /** Alpha latar kaca (atas, bawah) saat blur sungguhan aktif. */
    const val TINT_TOP_BLUR = 0.90f
    const val TINT_BOTTOM_BLUR = 0.86f

    /** Alpha latar datar saat blur tak tersedia (CSS: rgba(248,245,240,.96)). */
    const val TINT_FALLBACK = 0.96f

    /** Butiran kasar halus di atas kaca (alpha puncak 0..1) dan ukuran ubin dalam px. */
    const val GRAIN_ALPHA = 0.10f
    const val GRAIN_TILE_PX = 96

    /** Pantulan cahaya: sudut CSS, alpha awal, dan titik hilang (0..1 sepanjang garis gradasi). */
    const val SHEEN_ANGLE_DEG = 118f
    const val SHEEN_ALPHA = 0.6f
    const val SHEEN_END = 0.36f

    /** Garis tepi dalam (rim): tebal dp, alpha sorot atas dan bayangan bawah. */
    const val RIM_WIDTH_DP = 1.5f
    const val RIM_TOP_ALPHA = 0.95f
    const val RIM_BOTTOM_ALPHA = 0.12f

    /** Garis tengah gelembung kaca di belakang ikon yang terangkat (dp). */
    const val BUBBLE_DP = 50f

    fun supportsBlur(sdk: Int): Boolean = sdk >= MIN_BLUR_SDK

    /**
     * Tambahan ruang di sekeliling area yang diburamkan supaya tepinya mengambil warna tetangga
     * sungguhan (bukan pantulan tepi). Tiga sigma sudah cukup menampung hampir seluruh kernel.
     */
    fun edgePadPx(radiusPx: Float): Int = if (radiusPx <= 0f) 0 else ceil(radiusPx * 3f).toInt()

    data class Tint(val top: Float, val bottom: Float)

    fun tint(blur: Boolean): Tint =
        if (blur) Tint(TINT_TOP_BLUR, TINT_BOTTOM_BLUR) else Tint(TINT_FALLBACK, TINT_FALLBACK)

    /** Titik awal dan akhir garis gradasi, dalam piksel lokal kotak [width] x [height]. */
    data class Line(val x0: Float, val y0: Float, val x1: Float, val y1: Float)

    /**
     * Garis gradasi gaya CSS `linear-gradient(<angle>deg, ...)`: 0deg menuju atas, 90deg menuju
     * kanan, panjang garis = |w sin a| + |h cos a| dan berpusat di tengah kotak.
     */
    fun sheenLine(width: Float, height: Float, angleDeg: Float = SHEEN_ANGLE_DEG): Line {
        val a = angleDeg * PI.toFloat() / 180f
        val dx = sin(a)
        val dy = -cos(a)
        val half = (abs(width * sin(a)) + abs(height * cos(a))) / 2f
        val cx = width / 2f
        val cy = height / 2f
        return Line(cx - dx * half, cy - dy * half, cx + dx * half, cy + dy * half)
    }

    /** Jari-jari gelembung (dp) menurut seberapa terangkat ikon (0..1): tumbuh dari 0,6 ke 1. */
    fun bubbleScale(amount: Float): Float = 0.6f + 0.4f * amount.coerceIn(0f, 1f)
}
