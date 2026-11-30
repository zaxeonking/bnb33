package com.bnbcemilan.app.ui.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.R
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Intro versi sederhana Fase 4: logo memudar masuk di atas latar krem, tahan sebentar, lalu hilang.
 * Intro "goo" (dua titik menyatu) menyusul di Fase 9. Ada tombol Lewati.
 */
@Composable
fun IntroOverlay(onFinished: () -> Unit) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.8f) }
    val bgAlpha = remember { Animatable(1f) }
    var finishing by remember { mutableStateOf(false) }

    // Alur normal: masuk -> tahan -> keluar -> selesai.
    LaunchedEffect(Unit) {
        coroutineScope {
            launch { logoAlpha.animateTo(1f, tween(450)) }
            launch { logoScale.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
        }
        delay(900)
        finishing = true
    }
    // Keluar (dari alur normal maupun tombol Lewati).
    LaunchedEffect(finishing) {
        if (finishing) {
            coroutineScope {
                launch { logoAlpha.animateTo(0f, tween(300)) }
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
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = "BnB Cemilan",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .widthIn(max = 320.dp)
                .aspectRatio(492f / 512f)
                .graphicsLayer {
                    alpha = logoAlpha.value
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                },
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.7f))
                .border(1.dp, BnbColors.Line, RoundedCornerShape(50))
                .clickable(role = Role.Button) { finishing = true }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text("Lewati", color = BnbColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}
