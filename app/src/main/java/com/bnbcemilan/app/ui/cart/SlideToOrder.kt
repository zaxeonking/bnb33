package com.bnbcemilan.app.ui.cart

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.ui.components.rememberReducedMotion
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt

private val TrackHeight = 60.dp
private val KnobSize = 52.dp
private val KnobPad = 4.dp
private val Lime = Color(0xFFA5E85A)
private val Danger = Color(0xFFE53935)
private val DangerDeep = Color(0xFFB71C1C)

/** Geser sampai sejauh ini (0..1 dari panjang jalur) dihitung selesai. */
private const val COMPLETE_FRACTION = 0.85f

/**
 * Kekencangan bulatan mengejar jari (gaya lerp lenis.js): makin besar makin cepat menyusul. Bulatan tidak
 * lompat-lompat mengikuti tiap event sentuh, tapi meluncur halus; ~30 = ketinggalan sekitar 1-2 frame.
 */
private const val FOLLOW_RATE = 30f

/**
 * Tombol "geser untuk memesan" (gaya video referensi). Bulatan putih bergambar keranjang digeser ke
 * kanan, keranjang pelan-pelan berubah jadi centang sesuai jarak geseran; labelnya memudar mengikuti geseran, bulatan berubah hijau di ujung, lalu jalur berubah menjadi
 * baris konfirmasi: [Kembali] [centang hijau] [Batal]. Centang hijau = kirim pesanan.
 *
 * [onSlideComplete] dipanggil saat geseran selesai; kembalikan false bila form belum benar (bulatan
 * kembali ke awal, kolom yang salah ditandai oleh pemanggil).
 */
@Composable
internal fun SlideToOrder(
    submitting: Boolean,
    onSlideComplete: () -> Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var armed by remember { mutableStateOf(false) }
    val morph by animateFloatAsState(
        targetValue = if (armed) 1f else 0f,
        animationSpec = if (reduced) snap() else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "slideMorph",
    )
    val offset = remember { Animatable(0f) }
    // Posisi jari (target) dan pengejarnya; bulatan mengejar target tiap frame, bukan loncat per event.
    var dragTarget by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val followJob = remember { arrayOfNulls<Job>(1) }
    val knobScale by animateFloatAsState(
        targetValue = if (dragging && !reduced) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "knobScale",
    )
    // Penolakan: jalur memerah + ikon X bergetar saat form belum bisa dikirim.
    var rejected by remember { mutableStateOf(false) }
    val err by animateFloatAsState(
        targetValue = if (rejected) 1f else 0f,
        animationSpec = if (reduced) snap() else tween(160),
        label = "slideErr",
    )
    val shake = remember { Animatable(0f) }
    val currentSlideComplete by rememberUpdatedState(onSlideComplete)

    BoxWithConstraints(modifier.height(TrackHeight)) {
        val density = LocalDensity.current
        val maxPx = with(density) { (maxWidth - KnobSize - KnobPad * 2).toPx() }.coerceAtLeast(1f)
        val progress = (offset.value / maxPx).coerceIn(0f, 1f)

        fun backToStart() {
            scope.launch {
                offset.animateTo(
                    0f,
                    if (reduced) snap() else spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                )
            }
        }

        fun complete() {
            scope.launch {
                offset.animateTo(maxPx, if (reduced) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium))
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (currentSlideComplete()) {
                    armed = true
                } else {
                    rejected = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (!reduced) {
                        val amp = with(density) { 9.dp.toPx() }
                        for (dir in listOf(-1f, 1f, -1f, 1f, -0.6f, 0.6f, 0f)) {
                            shake.animateTo(dir * amp, tween(55))
                        }
                    }
                    delay(350)
                    rejected = false
                    offset.animateTo(
                        0f,
                        if (reduced) snap() else spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                    )
                }
            }
        }

        // ---- lapisan jalur geser (memudar saat berubah jadi baris konfirmasi)
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = 1f - morph
                    scaleX = 1f - 0.2f * morph
                    scaleY = 1f - 0.2f * morph
                },
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .shadow(5.dp, CircleShape, clip = false, ambientColor = Color(0x40435524), spotColor = Color(0x40435524))
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(lerp(BnbColors.Olive, Danger, err), lerp(BnbColors.OliveDeep, DangerDeep, err)))),
            ) {
                // Isian terang mengikuti bulatan.
                // Hanya tampak saat bulatan sudah bergeser; ujung kanannya bulat mengikuti bulatan
                // (tanpa ini, di posisi awal tampak kotak terang bertepi lurus di belakang bulatan).
                Box(
                    Modifier
                        .fillMaxHeight()
                        .width(with(density) { offset.value.toDp() } + KnobPad * 2 + KnobSize)
                        .graphicsLayer { alpha = (progress * 6f).coerceIn(0f, 1f) }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                )
                Text(
                    text = "Geser untuk memesan",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(start = KnobSize / 2)
                        .graphicsLayer { alpha = (1f - progress * 1.6f).coerceIn(0f, 1f) },
                )
            }
            val knobColor = lerp(lerp(Color.White, Lime, ((progress - 0.55f) / 0.35f).coerceIn(0f, 1f)), Danger, err)
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = KnobPad)
                    .offset { IntOffset((offset.value + shake.value).roundToInt(), 0) }
                    .size(KnobSize)
                    .graphicsLayer {
                        scaleX = knobScale
                        scaleY = knobScale
                    }
                    .shadow(4.dp, CircleShape, clip = false)
                    .background(knobColor, CircleShape)
                    .semantics {
                        contentDescription = "Geser ke kanan untuk memesan"
                        onClick(label = "Pesan sekarang") {
                            if (!armed) { complete(); true } else false
                        }
                    }
                    .pointerInput(maxPx, armed) {
                        if (armed) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = {
                                followJob[0]?.cancel()
                                dragging = true
                                scope.launch { offset.stop() }
                                dragTarget = offset.value
                                // Tiap frame: bulatan mengejar posisi jari dengan peluruhan eksponensial (lerp lenis).
                                followJob[0] = scope.launch {
                                    var last = withFrameNanos { it }
                                    while (true) {
                                        val now = withFrameNanos { it }
                                        val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                                        last = now
                                        val a = if (reduced) 1f else 1f - exp(-dt * FOLLOW_RATE)
                                        offset.snapTo(offset.value + (dragTarget - offset.value) * a)
                                    }
                                }
                            },
                            onHorizontalDrag = { change, dx ->
                                change.consume()
                                dragTarget = (dragTarget + dx).coerceIn(0f, maxPx)
                            },
                            onDragEnd = {
                                followJob[0]?.cancel()
                                dragging = false
                                if (dragTarget >= maxPx * COMPLETE_FRACTION) complete() else backToStart()
                            },
                            onDragCancel = {
                                followJob[0]?.cancel()
                                dragging = false
                                backToStart()
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (err > 0.5f) {
                    Icon(
                        BnbIcons.Close,
                        contentDescription = "Belum bisa memesan",
                        tint = Color.White,
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer { rotationZ = shake.value / 9.dp.toPx() * 14f },
                    )
                } else {
                    // Keranjang berubah pelan-pelan jadi centang mengikuti posisi geseran:
                    // mulai bergerak sedikit setelah digeser, sudah jadi ✓ utuh di titik selesai.
                    val pop by animateFloatAsState(
                        targetValue = if (progress >= 0.98f && !reduced) 1.18f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        label = "checkPop",
                    )
                    CartToCheckIcon(
                        progress = smooth(((progress - 0.06f) / (COMPLETE_FRACTION - 0.06f)).coerceIn(0f, 1f)),
                        tint = BnbColors.Dark,
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer {
                                scaleX = pop
                                scaleY = pop
                            },
                    )
                }
            }
        }

        // ---- lapisan konfirmasi: Kembali | centang hijau | Batal
        if (morph > 0.01f) {
            Row(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = morph },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Dua pil sama lebar (weight 1) mengapit centang: centang tepat di tengah jalur.
                ActionPill(
                    label = "Kembali",
                    icon = BnbIcons.Back,
                    enabled = !submitting,
                    modifier = Modifier.weight(1f).graphicsLayer { translationX = (1f - morph) * 40.dp.toPx() },
                ) {
                    armed = false
                    backToStart()
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier
                        .size(TrackHeight)
                        .graphicsLayer {
                            val s = 0.6f + 0.4f * morph
                            scaleX = s
                            scaleY = s
                        }
                        .shadow(8.dp, CircleShape, clip = false, ambientColor = Lime, spotColor = Lime)
                        .background(Lime, CircleShape)
                        .clip(CircleShape)
                        .semantics { contentDescription = if (submitting) "Mengirim pesanan" else "Kirim pesanan" }
                        .clickable(enabled = !submitting, role = Role.Button, onClick = onConfirm),
                    contentAlignment = Alignment.Center,
                ) {
                    if (submitting) {
                        CircularProgressIndicator(Modifier.size(26.dp), color = BnbColors.Dark, strokeWidth = 3.dp)
                    } else {
                        Icon(BnbIcons.Check, contentDescription = null, tint = BnbColors.Dark, modifier = Modifier.size(30.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                ActionPill(
                    label = "Batal",
                    icon = BnbIcons.Close,
                    enabled = !submitting,
                    modifier = Modifier.weight(1f).graphicsLayer { translationX = -(1f - morph) * 40.dp.toPx() },
                    onClick = onCancel,
                )
            }
        }
    }
}

private fun smooth(t: Float): Float = t * t * (3f - 2f * t)

// Garis keranjang (kanvas 24x24, urutan: gagang -> badan -> tepi atas) dan garis centang.
private val CartLine = listOf(
    Offset(2f, 3f), Offset(5f, 3f), Offset(6.4f, 9.6f), Offset(7.6f, 15.4f), Offset(8.4f, 16.7f),
    Offset(9.6f, 17f), Offset(18.2f, 17f), Offset(19.4f, 16.6f), Offset(20f, 15.5f),
    Offset(22f, 7f), Offset(6f, 7f),
)
private val CheckLine = listOf(Offset(5f, 12.5f), Offset(9.5f, 17f), Offset(19f, 7.5f))
private const val MORPH_POINTS = 48

/** Bagi garis menjadi [n] titik berjarak sama sepanjang garis, supaya dua bentuk bisa dicampur titik demi titik. */
private fun resample(pts: List<Offset>, n: Int): List<Offset> {
    val cum = FloatArray(pts.size)
    for (i in 1 until pts.size) cum[i] = cum[i - 1] + hypot(pts[i].x - pts[i - 1].x, pts[i].y - pts[i - 1].y)
    val total = cum.last()
    var seg = 1
    return List(n) { k ->
        val d = total * k / (n - 1)
        while (seg < pts.size - 1 && cum[seg] < d) seg++
        val span = (cum[seg] - cum[seg - 1]).coerceAtLeast(1e-6f)
        val t = ((d - cum[seg - 1]) / span).coerceIn(0f, 1f)
        Offset(
            pts[seg - 1].x + (pts[seg].x - pts[seg - 1].x) * t,
            pts[seg - 1].y + (pts[seg].y - pts[seg - 1].y) * t,
        )
    }
}

private val CartMorph by lazy { resample(CartLine, MORPH_POINTS) }
private val CheckMorph by lazy { resample(CheckLine, MORPH_POINTS) }

/**
 * Ikon keranjang yang berubah bentuk jadi centang. [progress] 0 = keranjang, 1 = centang.
 * Badan keranjang dilelehkan titik demi titik ke garis centang, roda mengecil lalu hilang.
 */
@Composable
private fun CartToCheckIcon(progress: Float, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val k = size.minDimension / 24f
        val p = progress.coerceIn(0f, 1f)
        val width = (2.0f + 0.6f * p) * k
        val path = Path()
        for (i in 0 until MORPH_POINTS) {
            val a = CartMorph[i]
            val b = CheckMorph[i]
            val x = (a.x + (b.x - a.x) * p) * k
            val y = (a.y + (b.y - a.y) * p) * k
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, tint, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Roda: mengecil dan hilang di separuh pertama perubahan.
        val wheel = (1f - p * 2f).coerceIn(0f, 1f)
        if (wheel > 0.01f) {
            val r = 2.2f * k * wheel
            drawCircle(tint.copy(alpha = wheel), r, Offset(9f * k, 21f * k))
            drawCircle(tint.copy(alpha = wheel), r, Offset(19f * k, 21f * k))
        }
    }
}

@Composable
private fun ActionPill(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .height(46.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .clip(CircleShape)
            .background(BnbColors.OliveDeep, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
