package com.bnbcemilan.app.ui.home

import androidx.compose.runtime.getValue

import androidx.compose.animation.core.FastOutSlowInEasing

import androidx.compose.animation.core.tween

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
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
    val subtitle: String,
    val background: Color,
    val accent: Color,
    /** Ganti dengan gambar banner sendiri (taruh di res/drawable-nodpi). Sementara memakai logo. */
    val image: Int,
)

private val Slides = listOf(
    BannerSlide(
        label = "Promo Spesial",
        title = "Jajan Enak, Harga Hemat!",
        subtitle = "Nikmati berbagai menu lezat di BnB Cemilan.",
        background = BnbColors.OliveDeep,
        accent = BnbColors.Orange,
        image = R.drawable.logo,
    ),
    BannerSlide(
        label = "Menu Favorit",
        title = "Camilan Favoritmu Ada di Sini",
        subtitle = "Pilih, tambah ke keranjang, selesai.",
        background = BnbColors.Brown,
        accent = BnbColors.Orange,
        image = R.drawable.logo,
    ),
    BannerSlide(
        label = "Pesan Praktis",
        title = "Pesan Online, Tinggal Ambil",
        subtitle = "Tanpa antre, tanpa ribet.",
        background = BnbColors.Olive,
        accent = BnbColors.OrangeDeep,
        image = R.drawable.logo,
    ),
)

private const val AUTO_SLIDE_MS = 3000L

/** Pager "tak berujung": halaman ke-N menampilkan slide N % 3, jadi geser kiri dari slide terakhir kembali ke slide 1. */
private const val LOOP_PAGES = 10_000

/** Banner geser (3 slide) dengan titik penanda; tombol "Pesan Sekarang" membuka tab Menu. */
@Composable
fun HomeBanner(onOrder: () -> Unit, modifier: Modifier = Modifier, scrollY: () -> Float = { 0f }) {
    val startPage = LOOP_PAGES / 2 - (LOOP_PAGES / 2) % Slides.size
    val pager = rememberPagerState(initialPage = startPage, pageCount = { LOOP_PAGES })
    val reduced = rememberReducedMotion()

    // Geser otomatis tiap 3 detik. Efek TIDAK boleh bergantung pada isScrollInProgress: animasi geser
    // sendiri mengubahnya jadi true, sehingga efek dibatalkan di tengah jalan dan banner macet.
    // Berhenti selama jari menyentuh banner; timer mulai ulang setelah dilepas.
    // Mode kurangi-animasi tetap berganti otomatis, hanya tanpa animasi geser.
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragged, reduced) {
        if (dragged) return@LaunchedEffect
        // Pindah tab saat banner sedang bergeser: state pager tersimpan di tengah dua slide (offset pecahan),
        // lalu ikut dipulihkan saat kembali ke Beranda sehingga banner terlihat nyangkut setengah geser.
        // Rapikan dulu ke slide terdekat sebelum timer jalan lagi. Dilewati bila pager memang sedang bergerak
        // (mis. meluncur setelah jari dilepas).
        if (pager.currentPageOffsetFraction != 0f && !pager.isScrollInProgress) {
            pager.scrollToPage(pager.currentPage)
        }
        while (true) {
            delay(AUTO_SLIDE_MS)
            if (reduced) pager.scrollToPage(pager.currentPage + 1)
            else pager.animateScrollToPage(pager.currentPage + 1, animationSpec = tween(650, easing = FastOutSlowInEasing))
        }
    }

    val shape = RoundedCornerShape(24.dp)
    // Tinggi banner = isi persis (tiap teks dikonversi sp->dp sendiri), minimal 208dp. Tinggi tetap 208dp
    // memotong tombol "Pesan Sekarang" saat font HP besar.
    val bannerHeight = with(androidx.compose.ui.platform.LocalDensity.current) {
        val content = 28.dp + 18.dp + 4.dp + 20.dp +
            15.sp.toDp() + 22.sp.toDp() * 2 + 16.sp.toDp() * 2 + 18.sp.toDp() + 6.dp + 8.dp
        if (content > 208.dp) content else 208.dp
    }
    Box(modifier.fillMaxWidth().height(bannerHeight).clip(shape)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            // Selisih posisi halaman terhadap tengah (-1..1): dipakai untuk paralaks antar-lapisan saat digeser.
            val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
            BannerPage(Slides[page % Slides.size], onOrder, offset, scrollY, reduced)
        }
        Row(
            Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val current = pager.currentPage % Slides.size
            repeat(Slides.size) { i ->
                val on = i == current
                // Titik aktif memanjang & menerang halus, bukan lompat.
                val w by androidx.compose.animation.core.animateDpAsState(if (on) 18.dp else 7.dp, tween(300, easing = FastOutSlowInEasing), label = "dotW")
                val a by androidx.compose.animation.core.animateFloatAsState(if (on) 0.95f else 0.45f, tween(300), label = "dotA")
                Box(
                    Modifier
                        .size(width = w, height = 7.dp)
                        .background(Color.White.copy(alpha = a), CircleShape),
                )
            }
        }
    }
}

@Composable
private fun BannerPage(
    slide: BannerSlide,
    onOrder: () -> Unit,
    pageOffset: Float,
    scrollY: () -> Float,
    reduced: Boolean,
) {
    // Tiga lapisan bergerak dengan kecepatan berbeda: lingkaran latar paling lambat, gambar sedang, teks paling cepat.
    val k = if (reduced) 0f else 1f
    // clipToBounds: lingkaran latar yang bergeser (paralaks) tidak boleh tergambar di luar halamannya, kalau tidak
    // lingkaran halaman tetangga muncul tiba-tiba di tepi halaman ini saat mulai digeser (terlihat jadi dua).
    Box(Modifier.fillMaxSize().clipToBounds().background(slide.background)) {
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                val shift = pageOffset * size.width * 0.6f * k
                val lift = (scrollY() * 0.10f).coerceIn(0f, 40.dp.toPx()) * k
                drawCircle(Color.White.copy(alpha = 0.09f), 72.dp.toPx(), Offset(size.width * 0.78f + shift, size.height * 0.18f + lift))
                drawCircle(Color.White.copy(alpha = 0.07f), 46.dp.toPx(), Offset(size.width * 0.52f + shift * 1.2f, size.height * 0.98f + lift * 1.5f))
            },
    )
    Row(
        Modifier
            .fillMaxSize()
            .graphicsLayer { translationX = pageOffset * size.width * 0.10f * k }
            .padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                slide.label,
                color = Color.White,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(slide.accent, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
            Text(
                slide.title,
                color = Color.White,
                fontSize = 18.sp,
                lineHeight = 22.sp,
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
                    .padding(start = 14.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Pesan Sekarang", color = Color.White, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Icon(BnbIcons.Chevron, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
        Box(
            Modifier
                .graphicsLayer {
                    translationX = pageOffset * size.width * 0.9f * k
                }
                .widthIn(max = 110.dp)
                .background(BnbColors.Cream, RoundedCornerShape(20.dp))
                .padding(8.dp),
        ) {
            Image(
                painter = painterResource(slide.image),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(88.dp).aspectRatio(492f / 512f),
            )
        }
    }
    }
}
