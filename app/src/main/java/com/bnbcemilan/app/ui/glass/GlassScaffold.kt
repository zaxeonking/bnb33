package com.bnbcemilan.app.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bnbcemilan.app.ui.theme.BnbColors

/**
 * Halaman dengan panel atas (cari + chip) yang MELAYANG di atas isi. Isi menggulir sampai ke bawah
 * panel; panel berupa kaca buram (blur di Android 12+, translusen di bawahnya) yang makin tampak
 * seiring isi digulir ([scrollFraction] 0 = di puncak, panel menyatu dengan latar; 1 = kaca penuh).
 *
 * [content] menerima tinggi panel; pakai sebagai ruang kosong di awal daftar supaya baris pertama
 * tidak tertutup saat di puncak.
 */
@Composable
fun GlassScaffold(
    scrollFraction: () -> Float,
    showHeader: Boolean,
    header: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (headerHeight: Dp) -> Unit,
) {
    // Sumber kaca khusus halaman ini: hanya isi yang menggulir (panel adalah saudaranya, bukan di dalamnya).
    val backdrop = rememberGlassBackdrop()
    val density = LocalDensity.current
    var headerPx by remember { mutableIntStateOf(0) }
    val headerHeight = if (showHeader) with(density) { headerPx.toDp() } else 0.dp
    val shape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)

    Box(modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().glassSource(backdrop).background(BnbColors.Cream)) {
            content(headerHeight)
        }
        if (showHeader) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onSizeChanged { headerPx = it.height },
            ) {
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = scrollFraction().coerceIn(0f, 1f) }
                        .shadow(12.dp, shape, clip = false, ambientColor = Color(0x402D2D2D), spotColor = Color(0x402D2D2D))
                        .glassPanel(backdrop, shape)
                        .border(1.dp, Color.White.copy(alpha = 0.7f), shape),
                )
                Column(Modifier.fillMaxWidth(), content = header)
            }
        }
    }
}
