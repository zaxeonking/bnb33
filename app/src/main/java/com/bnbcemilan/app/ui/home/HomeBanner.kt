package com.bnbcemilan.app.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.R
import com.bnbcemilan.app.ui.components.rememberReducedMotion
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.delay

private data class BannerSlide(
    val label: String,
    val title: String,
    /** Bagian judul yang diwarnai oranye. */
    val highlight: String,
    val subtitle: String,
    val background: Color,
    val accent: Color,
    /** Ganti dengan gambar banner sendiri (taruh di res/drawable-nodpi). Sementara memakai logo. */
    val image: Int,
) {
    /** Oranye terang agar terbaca di latar gelap. */
    val accentText: Color get() = Color(0xFFFFA63D)
}

private val Slides = listOf(
    BannerSlide(
        label = "Promo Spesial",
        title = "Jajan Enak Harga Hemat!",
        highlight = "Hemat!",
        subtitle = "Nikmati lezatnya bersama BnB Cemilan",
        background = BnbColors.OliveDeep,
        accent = BnbColors.Orange,
        image = R.drawable.logo,
    ),
    BannerSlide(
        label = "Menu Favorit",
        title = "Camilan Favorit Selalu Ada",
        highlight = "Selalu Ada",
        subtitle = "Pilih, tambah ke keranjang, selesai.",
        background = BnbColors.Brown,
        accent = BnbColors.Orange,
        image = R.drawable.logo,
    ),
    BannerSlide(
        label = "Pesan Praktis",
        title = "Pesan Online Tinggal Ambil",
        highlight = "Tinggal Ambil",
        subtitle = "Tanpa antre, tanpa ribet.",
        background = BnbColors.Olive,
        accent = BnbColors.OrangeDeep,
        image = R.drawable.logo,
    ),
)

private const val AUTO_SLIDE_MS = 4500L

/** Pager "tak berujung": halaman ke-N menampilkan slide N % 3, jadi geser kiri dari slide terakhir kembali ke slide 1. */
private const val LOOP_PAGES = 10_000

/** Banner geser (3 slide) dengan titik penanda; tombol "Pesan Sekarang" membuka tab Menu. */
@Composable
fun HomeBanner(onOrder: () -> Unit, modifier: Modifier = Modifier) {
    val startPage = LOOP_PAGES / 2 - (LOOP_PAGES / 2) % Slides.size
    val pager = rememberPagerState(initialPage = startPage, pageCount = { LOOP_PAGES })
    val reduced = rememberReducedMotion()

    // Geser otomatis; berhenti selama jari menyentuh dan timer mulai ulang tiap pindah halaman.
    LaunchedEffect(pager.currentPage, pager.isScrollInProgress, reduced) {
        if (reduced || pager.isScrollInProgress) return@LaunchedEffect
        delay(AUTO_SLIDE_MS)
        pager.animateScrollToPage(pager.currentPage + 1)
    }

    val shape = RoundedCornerShape(24.dp)
    Box(modifier.fillMaxWidth().height(212.dp).clip(shape)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            BannerPage(Slides[page % Slides.size], onOrder)
        }
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val current = pager.currentPage % Slides.size
            repeat(Slides.size) { i ->
                val on = i == current
                Box(
                    Modifier
                        .size(width = if (on) 18.dp else 7.dp, height = 7.dp)
                        .background(Color.White.copy(alpha = if (on) 0.95f else 0.45f), CircleShape),
                )
            }
        }
    }
}

@Composable
private fun BannerPage(slide: BannerSlide, onOrder: () -> Unit) {
    Row(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(slide.background, lerp(slide.background, Color.Black, 0.3f))))
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.06f), radius = size.height * 0.85f, center = Offset(size.width * 0.88f, size.height * 0.45f))
            }
            .padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 26.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier
                    .background(slide.accent, RoundedCornerShape(999.dp))
                    .padding(start = 8.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(BnbIcons.Megaphone, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                Text(slide.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            val titleText = buildAnnotatedString {
                append(slide.title)
                val i = slide.title.indexOf(slide.highlight)
                if (i >= 0) addStyle(SpanStyle(color = slide.accentText), i, i + slide.highlight.length)
            }
            Text(
                titleText,
                color = Color.White,
                fontSize = 22.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
            )
            Text(
                slide.subtitle,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2,
            )
            Row(
                Modifier
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(slide.accent)
                    .clickable(role = Role.Button, onClick = onOrder)
                    .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Pesan Sekarang", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Icon(BnbIcons.Chevron, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
        Box(
            Modifier
                .size(104.dp)
                .background(BnbColors.Cream, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(slide.image),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(76.dp).aspectRatio(492f / 512f),
            )
        }
    }
}
