package com.bnbcemilan.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Gerak dasar aplikasi. Semua helper menghormati [rememberReducedMotion]: bila animasi sistem dimatikan,
 * tampilan langsung ke keadaan akhir tanpa bergerak.
 */

/** Mengecil sedikit saat disentuh lalu memantul kembali. Pasang SEBELUM clickable (modifier terluar). */
fun Modifier.pressScale(pressedScale: Float = 0.96f): Modifier = composed {
    val reduced = rememberReducedMotion()
    val slop = with(LocalDensity.current) { 10.dp.toPx() }
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )
    this
        .pointerInput(Unit) {
            // Hanya mengamati (tidak menghabiskan event) supaya klik dan scroll tetap bekerja.
            awaitPointerEventScope {
                var downAt: Offset? = null
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull() ?: continue
                    if (!change.pressed) {
                        pressed = false
                        downAt = null
                    } else {
                        val start = downAt ?: change.position.also { downAt = it }
                        // Jari bergeser jauh = menggulir, bukan menekan: kembalikan ukuran.
                        pressed = (change.position - start).getDistance() < slop
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

/**
 * Muncul dari bawah sambil memudar masuk, berurutan menurut [index]. Hanya sekali per item
 * (tidak diputar ulang saat item bergulir keluar lalu masuk lagi atau saat tab dibuka ulang).
 */
fun Modifier.staggerIn(index: Int, stepMs: Int = 55, maxSteps: Int = 8): Modifier = composed {
    val reduced = rememberReducedMotion()
    var played by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (played || reduced) 1f else 0f) }
    val rise = with(LocalDensity.current) { 18.dp.toPx() }
    LaunchedEffect(Unit) {
        if (!played && !reduced) {
            delay((index.coerceIn(0, maxSteps) * stepMs).toLong())
            progress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        played = true
    }
    this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * rise
    }
}

/** Muncul membesar dengan pantulan kecil (mis. avatar profil). Sekali per tampilan pertama. */
fun Modifier.popIn(delayMs: Int = 0): Modifier = composed {
    val reduced = rememberReducedMotion()
    var played by rememberSaveable { mutableStateOf(false) }
    val scale = remember { Animatable(if (played || reduced) 1f else 0.6f) }
    val alpha = remember { Animatable(if (played || reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!played && !reduced) {
            delay(delayMs.toLong())
            coroutineScope {
                launch { alpha.animateTo(1f, tween(220)) }
                scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
            }
        }
        played = true
    }
    this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        this.alpha = alpha.value
    }
}

/** Berdenyut pelan tanpa henti (ikon hiasan, keadaan kosong). Dua elemen dengan parameter sama bergerak serempak. */
fun Modifier.breathing(amount: Float = 0.10f, periodMs: Int = 1800): Modifier = composed {
    val reduced = rememberReducedMotion()
    if (reduced) return@composed this
    val t = rememberInfiniteTransition(label = "breathing")
    val s by t.animateFloat(
        initialValue = 1f,
        targetValue = 1f + amount,
        animationSpec = infiniteRepeatable(tween(periodMs, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathingScale",
    )
    this.graphicsLayer {
        scaleX = s
        scaleY = s
    }
}

/** Melayang naik-turun pelan (ikon besar di keadaan kosong). */
fun Modifier.floating(distanceDp: Float = 5f, periodMs: Int = 2200): Modifier = composed {
    val reduced = rememberReducedMotion()
    if (reduced) return@composed this
    val px = with(LocalDensity.current) { distanceDp.dp.toPx() }
    val t = rememberInfiniteTransition(label = "floating")
    val y by t.animateFloat(
        initialValue = -px,
        targetValue = px,
        animationSpec = infiniteRepeatable(tween(periodMs, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floatingY",
    )
    this.graphicsLayer { translationY = y }
}
