package com.bnbcemilan.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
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
