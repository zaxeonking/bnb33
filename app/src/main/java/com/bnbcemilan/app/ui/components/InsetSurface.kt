package com.bnbcemilan.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Permukaan "cekung" (terpahat masuk): isi [fill], bayangan dalam di tepi atas, kilau tipis di tepi
 * bawah, dan garis tepi gradasi (gelap di atas, terang di bawah — kebalikan border timbul).
 * [depth] mengatur kedalaman (1 = normal; pakai >1 di atas warna gelap supaya cekungnya tetap terbaca).
 * Urutan: clip -> isi -> bayangan dalam -> border, jadi isi komponen di atasnya tidak ikut diredupkan.
 */
fun Modifier.insetSurface(
    shape: Shape,
    fill: Color,
    borderWidth: Dp = 1.5.dp,
    depth: Float = 1f,
    shadowColor: Color = Color(0xFF3A2A10),
    rimLight: Color = Color.White,
): Modifier = this
    .clip(shape)
    .background(fill)
    .drawBehind {
        val top = 10.dp.toPx()
        val bottom = 6.dp.toPx()
        drawRect(
            Brush.verticalGradient(
                0f to shadowColor.copy(alpha = (0.22f * depth).coerceAtMost(0.6f)),
                1f to Color.Transparent,
                startY = 0f, endY = top,
            ),
            size = Size(size.width, top),
        )
        drawRect(
            Brush.verticalGradient(
                0f to Color.Transparent,
                1f to rimLight.copy(alpha = 0.5f),
                startY = size.height - bottom, endY = size.height,
            ),
            topLeft = Offset(0f, size.height - bottom),
            size = Size(size.width, bottom),
        )
    }
    .border(
        borderWidth,
        Brush.verticalGradient(
            listOf(shadowColor.copy(alpha = (0.45f * depth).coerceAtMost(0.8f)), rimLight.copy(alpha = 0.7f)),
        ),
        shape,
    )
