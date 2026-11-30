package com.bnbcemilan.app.ui.overlay

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Aturan murni intro "goo" (dua titik saling mendekat, menyatu, lalu menjadi logo).
 * Semua fungsi menerima progres [0..1] dari satu animasi linear selama [TOTAL_MS], jadi bisa diuji
 * tanpa Compose. Urutan: tarik -> leher -> denyut -> ungkap logo.
 */
internal object GooIntro {
    /** Dua titik meluncur ke arah tengah, melambat saat hampir bersentuhan. */
    const val APPROACH_MS = 480

    /** Leher cairan memanjang lalu menebal sampai kedua titik menjadi satu. */
    const val NECK_MS = 400

    /** Denyut kecil (gepeng lalu kembali) setelah menyatu. */
    const val PULSE_MS = 240

    /** Gumpalan membesar dan memudar, logo muncul. */
    const val REVEAL_MS = 520

    /** Logo ditahan sebelum intro hilang. */
    const val HOLD_MS = 700L

    const val TOTAL_MS = APPROACH_MS + NECK_MS + PULSE_MS + REVEAL_MS

    /** Jari-jari titik, dp. */
    const val DOT_RADIUS_DP = 20f

    /** Jarak antartitik (dalam kelipatan jari-jari) tempat leher mulai terlihat. */
    const val BRIDGE_REACH = 3.2f

    /** Setengah jarak antartitik saat tahap leher dimulai, kelipatan jari-jari (jarak = 3,2 r). */
    const val NECK_START_HALF_GAP_R = 1.6f

    private const val SQUASH = 0.18f
    private const val BLOB_GROWTH = 2.5f
    private const val DOTS_FADE_IN = 0.06f

    private val total = TOTAL_MS.toFloat()
    val approachEnd: Float = APPROACH_MS / total
    val neckEnd: Float = (APPROACH_MS + NECK_MS) / total
    val pulseEnd: Float = (APPROACH_MS + NECK_MS + PULSE_MS) / total

    fun easeInOut(x: Float): Float {
        val t = x.coerceIn(0f, 1f)
        if (t < 0.5f) return 4f * t * t * t
        val u = -2f * t + 2f
        return 1f - u * u * u / 2f
    }

    /** Titik muncul perlahan di awal. */
    fun dotsIn(p: Float): Float = (p / DOTS_FADE_IN).coerceIn(0f, 1f)

    /**
     * Setengah jarak antara kedua pusat titik. Tahap tarik: dari [startHalfGap] ke 1,6 r (cepat lalu
     * melambat). Tahap leher: dari 1,6 r ke 0. Setelahnya 0 (satu gumpalan).
     */
    fun halfGap(p: Float, startHalfGap: Float, r: Float): Float {
        val neckGap = NECK_START_HALF_GAP_R * r
        val start = startHalfGap.coerceAtLeast(neckGap)
        val x = p.coerceIn(0f, 1f)
        return when {
            x < approachEnd -> {
                val t = x / approachEnd
                val inv = 1f - t
                val e = 1f - inv * inv * inv
                start + (neckGap - start) * e
            }
            x < neckEnd -> neckGap * (1f - easeInOut((x - approachEnd) / (neckEnd - approachEnd)))
            else -> 0f
        }
    }

    /** Kekuatan jembatan: 0 saat jarak >= [BRIDGE_REACH] r, 1 saat jarak <= 1 r. */
    fun bridgeStrength(distance: Float, r: Float): Float {
        if (r <= 0f) return 0f
        return ((BRIDGE_REACH * r - distance) / ((BRIDGE_REACH - 1f) * r)).coerceIn(0f, 1f)
    }

    /**
     * Bentuk jembatan antara dua lingkaran sejajar mendatar (pusat di x1 dan x2, jari-jari r).
     * [startX]/[endX] = titik tempel di tepi lingkaran, [attach] = tinggi tempel dari sumbu,
     * [control] = titik kontrol kurva (tinggi pinggang = (attach + control) / 2).
     */
    data class Bridge(val startX: Float, val endX: Float, val attach: Float, val control: Float)

    fun bridge(x1: Float, x2: Float, r: Float, strength: Float): Bridge? {
        if (strength <= 0f || r <= 0f || x2 - x1 < 1f) return null
        val a = r * 0.85f * strength
        val dx = sqrt(r * r - a * a)
        val waist = a * (0.15f + 0.85f * strength * strength)
        return Bridge(startX = x1 + dx, endX = x2 - dx, attach = a, control = 2f * waist - a)
    }

    /** Gepeng horizontal sesaat setelah menyatu: 0 -> puncak -> 0. */
    fun squash(p: Float): Float {
        val t = ((p - neckEnd) / (pulseEnd - neckEnd)).coerceIn(0f, 1f)
        return SQUASH * sin(PI * t).toFloat()
    }

    /** Progres tahap ungkap (0..1, sudah dihaluskan). */
    fun reveal(p: Float): Float = easeInOut((p - pulseEnd) / (1f - pulseEnd))

    fun blobScale(reveal: Float): Float = 1f + BLOB_GROWTH * reveal.coerceIn(0f, 1f)

    fun blobAlpha(reveal: Float): Float = 1f - reveal.coerceIn(0f, 1f)

    fun logoAlpha(reveal: Float): Float = reveal.coerceIn(0f, 1f)

    fun logoScale(reveal: Float): Float = 0.8f + 0.2f * reveal.coerceIn(0f, 1f)
}
