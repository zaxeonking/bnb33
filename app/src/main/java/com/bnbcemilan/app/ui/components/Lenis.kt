package com.bnbcemilan.app.ui.components

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Gulir "lenis" ala lenis.js: setelah jari dilepas, gulir meluncur dengan kurva ease-out yang panjang
 * dan lembut lalu mendarat pelan, bukan direm cepat seperti peluruhan eksponensial bawaan.
 *
 * Jarak luncur dihitung dari kecepatan jari lalu dianimasikan dengan ease-out kubik. Durasinya dipilih
 * supaya kecepatan awal luncuran = kecepatan jari (kurva kubik: v0 = 3 x jarak / durasi), jadi tidak ada
 * sentakan saat jari dilepas. Menyentuh layar lagi langsung menghentikan luncuran (bawaan Compose).
 */
@Composable
fun rememberLenisFling(glideMs: Int = LENIS_GLIDE_MS): FlingBehavior = remember(glideMs) { LenisFling(glideMs) }

/** Lama luncuran (ms) untuk sapuan normal. Makin besar = makin panjang & lembut. lenis.js memakai ~1200 ms. */
const val LENIS_GLIDE_MS = 1100

/** Batas jarak satu luncuran supaya sapuan sangat kencang tidak terbang terlalu jauh. */
private const val MAX_GLIDE_PX = 9000f

/** Ease-out kubik: mulai secepat jari, melambat halus sampai berhenti. */
private val LenisEasing = Easing { t -> val u = 1f - t; 1f - u * u * u }

private class LenisFling(private val glideMs: Int) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        if (abs(initialVelocity) <= 50f) return 0f
        val distance = (initialVelocity * glideMs / 1000f / 3f).coerceIn(-MAX_GLIDE_PX, MAX_GLIDE_PX)
        // Bila jarak terpotong batas, durasi ikut dipendekkan agar kecepatan awal tetap sama dengan jari.
        val duration = (abs(distance) * 3f / abs(initialVelocity) * 1000f).roundToInt().coerceIn(220, glideMs)

        var last = 0f
        var leftover = 0f
        AnimationState(initialValue = 0f).animateTo(distance, tween(duration, easing = LenisEasing)) {
            val delta = value - last
            val consumed = scrollBy(delta)
            last = value
            // Mentok di ujung daftar: hentikan luncuran, sisa kecepatan diteruskan (untuk efek overscroll).
            if (abs(delta - consumed) > 0.5f) {
                leftover = velocity
                cancelAnimation()
            }
        }
        return leftover
    }
}
