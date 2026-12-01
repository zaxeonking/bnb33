package com.bnbcemilan.app.ui.components

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.math.abs

/**
 * Gulir "lenis": setelah jari dilepas, gulir meluncur mulus dan melambat perlahan (peluruhan eksponensial
 * bergesekan rendah), bukan berhenti cepat. Dipakai di semua daftar & halaman yang bisa digulir.
 * [friction] makin kecil = luncuran makin panjang dan lembut (1f = bawaan Android).
 */
@Composable
fun rememberLenisFling(friction: Float = LENIS_FRICTION): FlingBehavior {
    return remember(friction) { LenisFling(exponentialDecay(frictionMultiplier = friction, absVelocityThreshold = 0.5f)) }
}

const val LENIS_FRICTION = 0.55f

private class LenisFling(private val decay: DecayAnimationSpec<Float>) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        if (abs(initialVelocity) <= 1f) return initialVelocity
        var lastValue = 0f
        var remaining = initialVelocity
        AnimationState(initialValue = 0f, initialVelocity = initialVelocity).animateDecay(decay) {
            val delta = value - lastValue
            val consumed = scrollBy(delta)
            lastValue = value
            remaining = velocity
            // Mentok di ujung daftar: hentikan luncuran.
            if (abs(delta - consumed) > 0.5f) cancelAnimation()
        }
        return remaining
    }
}
