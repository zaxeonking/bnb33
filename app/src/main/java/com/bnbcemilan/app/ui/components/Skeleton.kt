package com.bnbcemilan.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bnbcemilan.app.ui.theme.BnbColors

private val SkelColor = Color(0xFFEAE4D8)

/** Kotak kerangka (denyut transparansi; dimatikan bila animasi sistem mati). */
@Composable
internal fun Skel(modifier: Modifier = Modifier, height: Dp, widthFraction: Float = 1f, radius: Dp = 10.dp) {
    Box(
        modifier
            .fillMaxWidth(widthFraction)
            .heightIn(min = height, max = height)
            .skelPulse()
            .background(SkelColor, RoundedCornerShape(radius)),
    )
}

/** Bulatan kerangka (avatar, ikon). */
@Composable
internal fun SkelCircle(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .width(size)
            .height(size)
            .skelPulse()
            .background(SkelColor, CircleShape),
    )
}

@Composable
private fun Modifier.skelPulse(): Modifier {
    val reduced = rememberReducedMotion()
    if (reduced) return this
    val transition = rememberInfiniteTransition(label = "skel")
    val a by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "skelAlpha",
    )
    return this.alpha(a)
}

private val CardShape = RoundedCornerShape(18.dp)

/** Kerangka satu kartu produk. [compact] = ukuran baris geser Beranda. */
@Composable
internal fun ProductCardSkeleton(modifier: Modifier = Modifier, compact: Boolean = false) {
    val pad = if (compact) 10.dp else 12.dp
    Column(
        modifier
            .background(BnbColors.White, CardShape)
            .border(1.dp, BnbColors.Line.copy(alpha = 0.6f), CardShape)
            .padding(horizontal = pad, vertical = if (compact) 10.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Skel(height = 14.dp, widthFraction = 0.8f, radius = 6.dp)
        Skel(height = 14.dp, widthFraction = 0.5f, radius = 6.dp)
        Skel(height = 11.dp, widthFraction = 0.35f, radius = 6.dp)
        Box(Modifier.weight(1f))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Skel(height = 16.dp, widthFraction = 0.4f, radius = 6.dp)
            SkelCircle(if (compact) 30.dp else 36.dp)
        }
    }
}

/** Kerangka daftar menu: judul seksi + grid kartu (dipakai tab Menu saat katalog dimuat). */
@Composable
internal fun MenuGridSkeleton(columns: Int, modifier: Modifier = Modifier, rows: Int = 3) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { contentDescription = "Memuat menu" },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Skel(height = 22.dp, widthFraction = 0.4f, radius = 8.dp)
        repeat(rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(columns) { ProductCardSkeleton(Modifier.weight(1f).height(170.dp)) }
            }
        }
    }
}

/** Kerangka dua seksi Beranda: judul + baris kartu geser. */
@Composable
internal fun HomeSectionsSkeleton(cardWidth: Dp, cardHeight: Dp, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().semantics { contentDescription = "Memuat menu" }) {
        repeat(2) {
            Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
                Row(
                    Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    SkelCircle(26.dp)
                    Skel(Modifier.width(150.dp), height = 22.dp, radius = 8.dp)
                }
                Row(
                    Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    repeat(3) { ProductCardSkeleton(Modifier.width(cardWidth).height(cardHeight), compact = true) }
                }
            }
        }
    }
}

/** Kerangka keranjang: beberapa baris item + kartu ringkasan. */
@Composable
internal fun CartSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { contentDescription = "Memuat keranjang" },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(3) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(BnbColors.White, CardShape)
                    .border(1.dp, BnbColors.Line, CardShape)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Skel(height = 15.dp, widthFraction = 0.7f, radius = 6.dp)
                    Skel(height = 12.dp, widthFraction = 0.35f, radius = 6.dp)
                }
                Skel(Modifier.width(84.dp), height = 34.dp, radius = 17.dp)
            }
        }
        Skel(height = 90.dp, radius = 18.dp)
    }
}

/** Kerangka baris ulasan (bagian Ulasan di ProductSheet dan ReviewSheet). */
@Composable
internal fun ReviewsSkeleton(modifier: Modifier = Modifier, rows: Int = 2) {
    Column(
        modifier.fillMaxWidth().semantics { contentDescription = "Memuat ulasan" },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(rows) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(BnbColors.Cream, RoundedCornerShape(14.dp))
                    .border(1.dp, BnbColors.Line, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Skel(height = 12.dp, widthFraction = 0.3f, radius = 6.dp)
                Skel(height = 12.dp, radius = 6.dp)
                Skel(height = 12.dp, widthFraction = 0.6f, radius = 6.dp)
            }
        }
    }
}
