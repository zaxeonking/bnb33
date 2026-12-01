package com.bnbcemilan.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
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

/** Tinggi pita judul = bagian olive HeaderBridge di Beranda/Menu: 55% dari (kolom cari 50 dp + padding 2 x 10 dp). */
private val TitleBridgeHeight = 38.5.dp
private val TitleIconTint = Color(0xFFFFD08A)

/**
 * Pita judul halaman (Keranjang, Pesanan, Profil): pita olive bersambung dengan header utama dan
 * berujung bawah membulat 28 dp, sama dengan pita di Beranda dan Menu. Judul putih di tengah;
 * [trailing] untuk tombol di sisi kanan (pakai Modifier.align(Alignment.CenterEnd)).
 */
@Composable
fun TitleBridge(
    title: String,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 520.dp,
    icon: ImageVector? = null,
    trailing: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(BnbColors.Olive),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(Modifier.wrapWidth(maxWidth).height(TitleBridgeHeight)) {
            // Ikon yang sama di kedua sisi judul (simetris), warna emas seperti teks sapaan header.
            Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = TitleIconTint, modifier = Modifier.breathing(0.16f, 1400).size(20.dp))
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    title,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = Color.White,
                )
                if (icon != null) {
                    Spacer(Modifier.width(10.dp))
                    Icon(icon, contentDescription = null, tint = TitleIconTint, modifier = Modifier.breathing(0.16f, 1400).size(20.dp))
                }
            }
            trailing()
        }
    }
}
