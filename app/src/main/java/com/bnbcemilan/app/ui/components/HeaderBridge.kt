package com.bnbcemilan.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.bnbcemilan.app.ui.theme.BnbColors

/**
 * Sambungan latar header: pita olive yang menempel di bawah header utama dan menutupi separuh atas
 * isinya (kolom cari duduk di tengah tepi pita). Pita ikut menggulir bersama isi, jadi saat digulir
 * ia masuk ke belakang header utama yang terkunci (terpotong di tepi bawah header).
 */
@Composable
fun HeaderBridge(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .drawBehind {
                val h = size.height * 0.55f
                val r = 28.dp.toPx()
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            0f, 0f, size.width, h,
                            CornerRadius.Zero, CornerRadius.Zero,
                            CornerRadius(r), CornerRadius(r),
                        )
                    )
                }
                drawPath(path, BnbColors.Olive)
            },
    ) { content() }
}
