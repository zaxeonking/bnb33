package com.bnbcemilan.app.ui.overlay

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.R
import com.bnbcemilan.app.core.NightLock
import com.bnbcemilan.app.ui.components.rememberReducedMotion
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.delay

private val Gold = Color(0xFFFFD08A)

/**
 * Kunci malam (01.00–05.59 WIB): layar penuh + hitung mundur sampai 06.00 WIB.
 * Saat jam buka tiba tampil "Kami sudah buka!" sebentar (gembok terbuka), lalu memudar.
 * [nowTick] hanya pemicu agar hitung mundur dihitung ulang tiap detik.
 */
@Composable
fun NightLockOverlay(locked: Boolean, nowTick: Long) {
    var visible by remember { mutableStateOf(locked) }
    var opening by remember { mutableStateOf(false) }

    LaunchedEffect(locked) {
        if (locked) {
            opening = false
            visible = true
        } else if (visible) {
            opening = true
            delay(1900)
            visible = false
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(400)),
        exit = fadeOut(tween(800)),
    ) {
        // Selama kunci aktif: tombol Kembali tidak boleh menutup layar & sentuhan tidak tembus ke bawah.
        BackHandler(enabled = true) { }
        NightLockContent(opening = opening, nowTick = nowTick)
    }
}

@Composable
private fun NightLockContent(opening: Boolean, nowTick: Long) {
    val millis = remember(nowTick) { NightLock.millisToOpen() }
    val parts = remember(millis) { NightLock.countdownText(millis).split(':') }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Telan semua sentuhan supaya layar di bawah tidak bisa dipakai.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    down.consume()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to Color(0xFF6B8A3A),
                            0.38f to BnbColors.Olive,
                            1f to BnbColors.OliveDeep,
                        ),
                        center = Offset(size.width / 2f, 0f),
                        radius = size.maxDimension * 1.05f,
                    )
                )
                drawCircle(Color.White.copy(alpha = 0.09f), 170.dp.toPx(), Offset(size.width + 60.dp.toPx(), size.height + 50.dp.toPx()))
                drawCircle(Color.White.copy(alpha = 0.07f), 110.dp.toPx(), Offset(30.dp.toPx(), 40.dp.toPx()))
            }
            .systemBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 400.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val logoShape = RoundedCornerShape(16.dp)
            Box(
                Modifier
                    .shadow(8.dp, logoShape, ambientColor = Color(0x40000000), spotColor = Color(0x40000000))
                    .background(BnbColors.Cream, logoShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = "BnB Cemilan",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(52.dp).aspectRatio(492f / 512f),
                )
            }
            LockIcon(opening)
            Column(
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = if (opening) "Kami sudah buka!" else "BnB Cemilan lagi istirahat",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (opening) {
                        androidx.compose.ui.text.AnnotatedString("Selamat pagi, Sobat Cemilan. Yuk jajan!")
                    } else {
                        buildAnnotatedString {
                            append("Pemesanan tutup pukul 01.00–05.59 WIB.\nKami buka lagi pukul ")
                            withStyle(SpanStyle(color = Gold, fontWeight = FontWeight.Bold)) { append("06.00 WIB") }
                            append(".")
                        }
                    },
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                )
            }
            Countdown(parts, hidden = opening)
        }
    }
}

@Composable
private fun Countdown(parts: List<String>, hidden: Boolean) {
    val h = parts.getOrElse(0) { "00" }
    val m = parts.getOrElse(1) { "00" }
    val s = parts.getOrElse(2) { "00" }
    Row(
        Modifier
            .padding(top = 6.dp)
            .alpha(if (hidden) 0f else 1f)
            .semantics { contentDescription = "Waktu menuju buka: $h jam $m menit $s detik" },
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CountBox(h, "Jam")
        Colon()
        CountBox(m, "Menit")
        Colon()
        CountBox(s, "Detik")
    }
}

@Composable
private fun Colon() {
    Text(":", color = Gold, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, modifier = Modifier.padding(top = 10.dp))
}

@Composable
private fun CountBox(value: String, label: String) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .widthIn(min = 64.dp)
            .background(Color.White.copy(alpha = 0.12f), shape)
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .padding(horizontal = 6.dp)
            .padding(top = 10.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            value,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 30.sp,
            lineHeight = 33.sp,
            style = TextStyle(fontFamily = com.bnbcemilan.app.ui.theme.BnbFontFamily, fontFeatureSettings = "tnum"),
        )
        Text(label.uppercase(), color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

/** Gembok digambar sendiri (Canvas): badan oranye, lubang kunci, gagang krem. Gagang terangkat saat "buka". */
@Composable
private fun LockIcon(opening: Boolean) {
    val reduced = rememberReducedMotion()
    val lift = remember { Animatable(0f) }
    LaunchedEffect(opening) {
        if (reduced) lift.snapTo(if (opening) 1f else 0f)
        else lift.animateTo(if (opening) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
    }
    val sway = if (reduced || opening) {
        0f
    } else {
        val t = rememberInfiniteTransition(label = "lockSway")
        val v by t.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(1600), RepeatMode.Reverse),
            label = "lockSwayValue",
        )
        v
    }
    Box(
        Modifier
            .padding(top = 6.dp, bottom = 2.dp)
            .size(width = 96.dp, height = 112.dp)
            .graphicsLayer { translationY = -4.dp.toPx() * sway }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val bodyTop = size.height - 66.dp.toPx()
            val strokeW = 10.dp.toPx()

            // Gagang: busur separuh lingkaran + dua kaki; terangkat & miring saat membuka.
            val shW = 60.dp.toPx()
            val shH = 58.dp.toPx()
            val left = (w - shW) / 2f
            val dy = -16.dp.toPx() * lift.value
            val rot = -32f * lift.value
            withTransform({
                translate(0f, dy)
                rotate(rot, Offset(left + shW, shH))
            }) {
                val r = shW / 2f
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(left + strokeW / 2f, bodyTop + 2.dp.toPx())
                    lineTo(left + strokeW / 2f, shW / 2f)
                    arcTo(
                        androidx.compose.ui.geometry.Rect(left + strokeW / 2f, strokeW / 2f, left + shW - strokeW / 2f, shW - strokeW / 2f + 0f),
                        180f, 180f, false,
                    )
                    lineTo(left + shW - strokeW / 2f, bodyTop + 2.dp.toPx())
                }
                drawPath(path, BnbColors.Cream, style = Stroke(width = strokeW, cap = StrokeCap.Butt))
            }

            // Badan
            val bodyScale = 1f + 0.08f * (lift.value * (1f - lift.value) * 4f)
            val pivotY = bodyTop + 33.dp.toPx()
            withTransform({
                scale(bodyScale, bodyScale, Offset(w / 2f, pivotY))
            }) {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFFF59E0B), BnbColors.Orange, BnbColors.OrangeDeep),
                        start = Offset(0f, bodyTop),
                        end = Offset(w, size.height),
                    ),
                    topLeft = Offset(0f, bodyTop),
                    size = Size(w, 66.dp.toPx()),
                    cornerRadius = CornerRadius(16.dp.toPx()),
                )
                val key = Color(0xFF5B3A10)
                drawCircle(key, 7.dp.toPx(), Offset(w / 2f, bodyTop + 25.dp.toPx()))
                drawRoundRect(
                    key,
                    topLeft = Offset(w / 2f - 3.dp.toPx(), bodyTop + 28.dp.toPx()),
                    size = Size(6.dp.toPx(), 17.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
            }
        }
    }
}
