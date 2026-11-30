package com.bnbcemilan.app.ui.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.bnbcemilan.app.R
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Intro "goo" (Fase 9): dua titik (cokelat dan oranye) saling mendekat, ditarik leher cairan,
 * menyatu, berdenyut, lalu gumpalan membesar sambil memudar menjadi logo. Logo ditahan sebentar,
 * lalu seluruh intro memudar. Dengan [reducedMotion] hanya logo yang memudar masuk (tanpa titik).
 * Tidak ada tombol Lewati.
 */
@Composable
fun IntroOverlay(onFinished: () -> Unit, reducedMotion: Boolean = false) {
    val goo = !reducedMotion
    val progress = remember { Animatable(0f) }
    val exit = remember { Animatable(1f) }
    val bgAlpha = remember { Animatable(1f) }
    var finishing by remember { mutableStateOf(false) }

    // Alur normal: animasi masuk -> tahan -> keluar -> selesai.
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(if (goo) GooIntro.TOTAL_MS else 400, easing = LinearEasing))
        delay(GooIntro.HOLD_MS)
        finishing = true
    }
    LaunchedEffect(finishing) {
        if (finishing) {
            coroutineScope {
                launch { exit.animateTo(0f, tween(300)) }
                launch { bgAlpha.animateTo(0f, tween(350)) }
            }
            onFinished()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = bgAlpha.value }
            .background(BnbColors.Cream)
            .pointerInput(Unit) { /* telan sentuhan */ },
        contentAlignment = Alignment.Center,
    ) {
        if (goo) {
            Canvas(Modifier.fillMaxSize()) {
                val p = progress.value
                val reveal = GooIntro.reveal(p)
                val alpha = GooIntro.dotsIn(p) * GooIntro.blobAlpha(reveal)
                if (alpha <= 0f) return@Canvas

                val r = GooIntro.DOT_RADIUS_DP.dp.toPx()
                val cx = size.width / 2f
                val cy = size.height / 2f
                val startHalfGap = minOf(size.width * 0.34f, 150.dp.toPx())
                val gap = GooIntro.halfGap(p, startHalfGap, r)
                val strength = GooIntro.bridgeStrength(2f * gap, r)

                // Makin dekat, warna kedua titik makin melebur ke satu warna.
                val mid = lerp(BnbColors.Brown, BnbColors.Orange, 0.5f)
                val colorA = lerp(BnbColors.Brown, mid, strength).copy(alpha = alpha)
                val colorB = lerp(BnbColors.Orange, mid, strength).copy(alpha = alpha)

                val squash = GooIntro.squash(p)
                val grow = GooIntro.blobScale(reveal)
                val x1 = cx - gap
                val x2 = cx + gap

                withTransform({
                    scale(
                        scaleX = grow * (1f + squash),
                        scaleY = grow * (1f - squash),
                        pivot = Offset(cx, cy),
                    )
                }) {
                    drawCircle(colorA, radius = r, center = Offset(x1, cy))
                    drawCircle(colorB, radius = r, center = Offset(x2, cy))
                    val bridge = GooIntro.bridge(x1, x2, r, strength)
                    if (bridge != null) {
                        val path = Path().apply {
                            moveTo(bridge.startX, cy - bridge.attach)
                            quadraticBezierTo(cx, cy - bridge.control, bridge.endX, cy - bridge.attach)
                            lineTo(bridge.endX, cy + bridge.attach)
                            quadraticBezierTo(cx, cy + bridge.control, bridge.startX, cy + bridge.attach)
                            close()
                        }
                        drawPath(
                            path,
                            Brush.horizontalGradient(
                                0f to colorA,
                                1f to colorB,
                                startX = x1,
                                endX = x2,
                            ),
                        )
                    }
                }
            }
        }
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = "BnB Cemilan",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .widthIn(max = 320.dp)
                .aspectRatio(492f / 512f)
                .graphicsLayer {
                    val reveal = if (goo) GooIntro.reveal(progress.value) else progress.value
                    alpha = GooIntro.logoAlpha(reveal) * exit.value
                    val s = GooIntro.logoScale(reveal)
                    scaleX = s
                    scaleY = s
                },
        )
    }
}
