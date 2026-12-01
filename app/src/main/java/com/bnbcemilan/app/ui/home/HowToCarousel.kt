package com.bnbcemilan.app.ui.home

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.bnbcemilan.app.R
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlin.math.abs
import kotlinx.coroutines.launch

private data class HowStep(val image: Int, val title: String, val text: String)

private val Steps = listOf(
    HowStep(R.drawable.cara_pesan_1, "Pilih Menu", "Telusuri menu per kategori atau cari jajanan favoritmu, lalu tekan tombol + untuk menambahkan."),
    HowStep(R.drawable.cara_pesan_2, "Cek Keranjang", "Atur jumlah dengan + / −, hapus yang tidak jadi, lalu tekan Lanjut Pesan."),
    HowStep(R.drawable.cara_pesan_3, "Isi Data Pesanan", "Isi nama dan kelas, pilih Ambil sendiri atau Diantar, tulis catatan bila perlu, lalu pilih QRIS atau Cash."),
    HowStep(R.drawable.cara_pesan_4, "Bayar & Geser", "QRIS: scan, bayar sesuai nominal, unggah bukti. Cash: pilih uang pas atau kembali. Lalu geser tombol untuk memesan; pantau statusnya di tab Pesanan."),
)

/** Carousel "Cara Pesan": geser dengan snap ke tengah, titik penunjuk, dan panah (muncul bila bisa digeser). */
@Composable
fun HowToCarousel(modifier: Modifier = Modifier) {
    val screenW = LocalConfiguration.current.screenWidthDp
    val slideWidth = when {
        screenW >= 960 -> ((minOf(screenW, 1200) - 32 - 48) / 4f).dp
        screenW >= 600 -> 250.dp
        else -> minOf(screenW * 0.72f, 270f).dp
    }
    val state = rememberLazyListState()
    val snap = rememberSnapFlingBehavior(state, SnapPosition.Center)
    val scope = rememberCoroutineScope()

    val current by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2f - center) }?.index ?: 0
        }
    }
    val scrollable by remember { derivedStateOf { state.canScrollBackward || state.canScrollForward } }

    fun goTo(target: Int) {
        val i = target.coerceIn(0, Steps.lastIndex)
        scope.launch {
            val info = state.layoutInfo
            val itemSize = info.visibleItemsInfo.firstOrNull()?.size ?: 0
            val viewport = info.viewportEndOffset - info.viewportStartOffset
            // offset = jarak yang menggeser item ke kiri; negatif = item lebih ke kanan (tengah layar)
            val offset = info.beforeContentPadding - (viewport - itemSize) / 2
            state.animateScrollToItem(i, offset)
        }
    }

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        LazyRow(
            state = state,
            flingBehavior = snap,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(Steps) { i, step ->
                Slide(step, i + 1, Modifier.width(slideWidth))
            }
        }
        if (scrollable) {
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ArrowButton("‹", "Langkah sebelumnya", enabled = current > 0) { goTo(current - 1) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Steps.indices.forEach { i ->
                        val active = i == current
                        Box(
                            Modifier
                                .animateContentSize(tween(250))
                                .height(9.dp)
                                .width(if (active) 24.dp else 9.dp)
                                .clip(CircleShape)
                                .background(if (active) BnbColors.Orange else Color(0xFFD9D3C8))
                                .semantics { contentDescription = "Langkah ${i + 1}" }
                                .clickable(role = Role.Tab) { goTo(i) }
                        )
                    }
                }
                ArrowButton("›", "Langkah berikutnya", enabled = current < Steps.lastIndex) { goTo(current + 1) }
            }
        }
    }
}

@Composable
private fun Slide(step: HowStep, number: Int, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val frame = RoundedCornerShape(26.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(390f / 844f)
                .shadow(8.dp, frame, ambientColor = Color(0x302D2D2D), spotColor = Color(0x302D2D2D))
                .clip(frame)
                .background(BnbColors.Dark)
                .padding(6.dp)
        ) {
            Image(
                painter = painterResource(step.image),
                contentDescription = "Langkah $number: ${step.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(21.dp))
                    .background(BnbColors.White),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(30.dp).background(BnbColors.Orange, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("$number", color = BnbColors.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
            Column {
                Text(step.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, color = BnbColors.Dark)
                Text(step.text, fontSize = 13.sp, lineHeight = 19.sp, color = BnbColors.Muted, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
private fun ArrowButton(symbol: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .background(BnbColors.White, CircleShape)
            .border(1.5.dp, BnbColors.Line, CircleShape)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, fontSize = 24.sp, color = BnbColors.OliveDeep, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 3.dp))
    }
}
