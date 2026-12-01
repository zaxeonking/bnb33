package com.bnbcemilan.app.ui.cart

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
 * Tombol "geser untuk memesan" (gaya video referensi). Bulatan putih bergambar keranjang digeser ke
 * kanan; labelnya memudar mengikuti geseran, bulatan berubah hijau di ujung, lalu jalur berubah menjadi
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
                offset.animateTo(maxPx, if (reduced) snap() else tween(110))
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
            val knobColor = lerp(lerp(Color.White, Lime, ((progress - 0.8f) / 0.2f).coerceIn(0f, 1f)), Danger, err)
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = KnobPad)
                    .offset { IntOffset((offset.value + shake.value).roundToInt(), 0) }
                    .size(KnobSize)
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
                            onDragStart = { scope.launch { offset.stop() } },
                            onHorizontalDrag = { change, dx ->
                                change.consume()
                                scope.launch { offset.snapTo((offset.value + dx).coerceIn(0f, maxPx)) }
                            },
                            onDragEnd = { if (offset.value >= maxPx * COMPLETE_FRACTION) complete() else backToStart() },
                            onDragCancel = { backToStart() },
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
                    Icon(BnbIcons.Cart, contentDescription = null, tint = BnbColors.Dark, modifier = Modifier.size(26.dp))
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
