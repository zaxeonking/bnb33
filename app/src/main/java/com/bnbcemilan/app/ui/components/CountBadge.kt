package com.bnbcemilan.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.core.BadgeText
import com.bnbcemilan.app.ui.theme.BnbColors

/** Badge angka oranye (keranjang, lonceng). Tersembunyi bila 0; berdenyut saat angka berubah. */
@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    val text = BadgeText.of(count)
    val reduced = rememberReducedMotion()
    val scale = remember { Animatable(1f) }
    var last by remember { mutableIntStateOf(count) }
    LaunchedEffect(count) {
        if (count != last) {
            last = count
            if (!reduced) {
                scale.animateTo(1.35f, tween(140))
                scale.animateTo(1f, tween(200))
            }
        }
    }
    if (text == null) return
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .height(21.dp)
            .widthIn(min = 21.dp)
            .background(BnbColors.Orange, CircleShape)
            .border(2.dp, BnbColors.Cream, CircleShape)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = BnbColors.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            textAlign = TextAlign.Center,
            // Tanpa padding font bawaan + garis teks dipangkas simetris, supaya angka
            // tepat di tengah lingkaran (sebelumnya turun/"mendem" ke bawah).
            style = TextStyle(
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both,
                ),
            ),
        )
    }
}

/**
 * Angka keranjang yang ditaruh DI DALAM badan keranjang pada ikon (bukan lencana di pojok), supaya
 * tidak menabrak tombol di atas tab bar. Tanpa lingkaran; putih tebal di dalam garis keranjang.
 * Ukuran tetap (tidak ikut skala font sistem) agar selalu muat di dalam keranjang. Tersembunyi bila 0.
 */
@Composable
fun CartBasketCount(count: Int, modifier: Modifier = Modifier) {
    val text = BadgeText.of(count)
    val reduced = rememberReducedMotion()
    val scale = remember { Animatable(1f) }
    var last by remember { mutableIntStateOf(count) }
    LaunchedEffect(count) {
        if (count != last) {
            last = count
            if (!reduced) {
                scale.animateTo(1.3f, tween(140))
                scale.animateTo(1f, tween(200))
            }
        }
    }
    if (text == null) return
    val size = when (text.length) {
        1 -> 10.dp
        2 -> 8.dp
        else -> 6.5.dp
    }
    val fontSize = with(LocalDensity.current) { size.toSp() }
    val textStyle = TextStyle(
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both,
        ),
    )
    // Angka terpahat masuk: lapisan terang di bawah-kanan, lapisan gelap di atas-kiri, isi krem di tengah.
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
        contentAlignment = Alignment.Center,
    ) {
        for ((color, dx, dy) in listOf(
            Triple(Color.White.copy(alpha = 0.5f), 0.7.dp, 0.7.dp),
            Triple(Color(0xFF5A2D00).copy(alpha = 0.8f), (-0.7).dp, (-0.7).dp),
            Triple(Color(0xFFFFF1DC), 0.dp, 0.dp),
        )) {
            Text(
                text = text,
                color = color,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
                modifier = Modifier.offset(dx, dy),
                style = textStyle,
            )
        }
    }
}
