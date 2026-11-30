package com.bnbcemilan.app.ui.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.ui.components.CountBadge
import com.bnbcemilan.app.ui.components.rememberReducedMotion
import com.bnbcemilan.app.ui.glass.GlassBackdrop
import com.bnbcemilan.app.ui.glass.drawGlassBubble
import com.bnbcemilan.app.ui.glass.glassPanel
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors

private val DockHeight = 64.dp

/** Tinggi bar + jarak bawah, dipakai layar untuk memberi ruang agar isi tidak tertutup. */
val TabBarSpace: Dp = DockHeight + 24.dp

private fun AppTab.icon(): ImageVector = when (this) {
    AppTab.HOME -> BnbIcons.Home
    AppTab.MENU -> BnbIcons.Menu
    AppTab.CART -> BnbIcons.Cart
    AppTab.ORDERS -> BnbIcons.Orders
}

/**
 * Tab bar "kaca" mengambang. Bisa diketuk atau digeser mengikuti jari (Fase 9): geser horizontal
 * terkunci setelah 8dp, ikon di bawah jari naik keluar kapsul, indikator cair mengikuti, halaman
 * tidak ikut bergerak. Tujuan = tab tempat ikon berada saat jari diangkat (lihat [TabDrag]).
 * Latar kaca: di Android 12+ memburamkan isi halaman di belakangnya ([backdrop]); di Android 6-11
 * memakai latar translusen hampir pekat + garis tepi (lihat `ui/glass`).
 */
@Composable
fun BnbTabBar(
    selected: AppTab,
    cartCount: Int,
    onSelect: (AppTab) -> Unit,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
) {
    val tabs = AppTab.entries
    val reduced = rememberReducedMotion()
    val shape = CircleShape
    // Label tab tidak ikut membesar di atas 1,3x supaya "KERANJANG" tetap muat.
    val base = LocalDensity.current
    val capped = Density(base.density, base.fontScale.coerceAtMost(1.3f))
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)

    CompositionLocalProvider(LocalDensity provides capped) {
        Box(
            modifier = modifier
                .height(DockHeight)
                .shadow(14.dp, shape, ambientColor = Color(0x402D2D2D), spotColor = Color(0x402D2D2D))
                .glassPanel(backdrop, shape)
                .border(1.dp, Color.White.copy(alpha = 0.7f), shape),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(6.dp)) {
                val density = LocalDensity.current
                val itemWidth = maxWidth / tabs.size
                val itemPx = with(density) { itemWidth.toPx() }
                val index = tabs.indexOf(selected)
                val spec: AnimationSpec<Float> =
                    if (reduced) snap() else tween(TabDrag.ANIM_MS, easing = SettleEasing)

                // Posisi indikator (px). Saat jari menggeser, nilainya dipegang di dragBlob.
                val blob = remember { Animatable(index * itemPx) }
                var dragging by remember { mutableStateOf(false) }
                var dragBlob by remember { mutableFloatStateOf(0f) }
                val blobPx = if (dragging) dragBlob else blob.value

                // Pindah tab lewat ketukan / tombol Kembali / notifikasi: indikator meluncur ke sana.
                LaunchedEffect(index, itemPx) {
                    if (!dragging) {
                        val goal = index * itemPx
                        if (blob.targetValue != goal) blob.animateTo(goal, spec)
                    }
                }

                val lift by animateFloatAsState(
                    targetValue = if (dragging) 1f else 0f,
                    animationSpec = if (reduced) snap() else spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                    label = "tabLift",
                )

                Box(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(itemPx, tabs.size, screenWidthDp) {
                            val lockPx = TabDrag.LOCK_DP.dp.toPx()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                val tracker = VelocityTracker()
                                tracker.addPosition(down.uptimeMillis, down.position)
                                val startX = down.position.x
                                val startY = down.position.y
                                val startBlob = blob.value
                                var locked = false
                                var hovered = TabDrag.tabAt(startBlob, itemPx, tabs.size)
                                var lastDx = 0f
                                var lastBlob = startBlob

                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    val dx = change.position.x - startX
                                    val dy = change.position.y - startY

                                    if (!locked) {
                                        if (change.pressed) {
                                            if (abs(dx) >= lockPx && abs(dx) > abs(dy)) {
                                                locked = true
                                                dragging = true
                                                scope.launch { blob.stop() }
                                            } else if (abs(dy) >= lockPx) {
                                                break // gerak vertikal: bukan geser tab, biarkan ketukan/gestur lain
                                            }
                                        } else {
                                            break // diangkat sebelum terkunci: ketukan biasa
                                        }
                                    }

                                    if (locked) {
                                        change.consume()
                                        lastDx = dx
                                        lastBlob = TabDrag.clampBlob(startBlob, dx, itemPx, tabs.size)
                                        dragBlob = lastBlob
                                        val now = TabDrag.tabAt(lastBlob, itemPx, tabs.size)
                                        if (now != hovered) {
                                            hovered = now
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        if (!change.pressed) {
                                            val vx = tracker.calculateVelocity().x
                                            val dpPerMs = vx / density.density / 1000f
                                            val dxDp = lastDx / density.density
                                            val dest = TabDrag.destination(
                                                startIndex = TabDrag.tabAt(startBlob, itemPx, tabs.size),
                                                blobPx = lastBlob,
                                                dx = dxDp,
                                                velocity = dpPerMs,
                                                itemWidth = itemPx,
                                                screenWidthDp = screenWidthDp,
                                                count = tabs.size,
                                            )
                                            val from = lastBlob
                                            scope.launch {
                                                blob.snapTo(from)
                                                dragging = false
                                                if (tabs[dest] != currentSelected) currentOnSelect(tabs[dest])
                                                blob.animateTo(dest * itemPx, spec)
                                            }
                                            break
                                        }
                                    }
                                }
                            }
                        },
                ) {
                    // Indikator aktif (melar sedikit saat digeser, seperti tetesan cair)
                    Box(
                        Modifier
                            .offset { IntOffset(blobPx.roundToInt(), 0) }
                            .width(itemWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = 1f + 0.12f * lift
                                scaleY = 1f - 0.06f * lift
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(BnbColors.Olive.copy(alpha = 0.24f), BnbColors.Olive.copy(alpha = 0.12f))
                                )
                            )
                            .border(1.dp, BnbColors.Olive.copy(alpha = 0.3f), CircleShape)
                    )

                    Row(Modifier.fillMaxSize()) {
                        tabs.forEachIndexed { i, tab ->
                            TabItem(
                                tab = tab,
                                isSelected = tab == selected,
                                proximity = TabDrag.proximity(blobPx, itemPx, i),
                                lift = lift,
                                badge = if (tab == AppTab.CART) cartCount else 0,
                                onClick = { onSelect(tab) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Percepatan lembut dengan sedikit melampaui tujuan lalu mengendap (rasa "cair"). */
private val SettleEasing = CubicBezierEasing(0.22f, 1.25f, 0.36f, 1f)

@Composable
private fun TabItem(
    tab: AppTab,
    isSelected: Boolean,
    /** 1 bila indikator tepat di tab ini, 0 bila sejauh satu tab atau lebih (mengikuti indikator). */
    proximity: Float,
    /** 0..1: seberapa "terangkat" ikon saat jari menggeser. */
    lift: Float,
    badge: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = lerp(BnbColors.Brown, BnbColors.Olive, proximity)
    val description = when {
        tab == AppTab.CART && badge > 0 -> "Keranjang, $badge item"
        else -> tab.label.lowercase().replaceFirstChar { it.uppercase() }
    }
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick)
            .semantics {
                this.selected = isSelected
                contentDescription = description
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    // Ikon di bawah jari membesar dan naik keluar dari kapsul (tidak ada clip).
                    val grow = 0.18f * proximity + 0.22f * lift * proximity
                    scaleX = 1f + grow
                    scaleY = 1f + grow
                    translationY = -(1.dp.toPx() * proximity) - (14.dp.toPx() * lift * proximity)
                }
                // Gelembung kaca kecil di belakang ikon yang terangkat; ikut transformasi di atas.
                .drawBehind { drawGlassBubble(lift * proximity) },
        ) {
            Icon(
                imageVector = tab.icon(),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(22.dp),
            )
            if (tab == AppTab.CART) {
                CountBadge(count = badge, modifier = Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-8).dp))
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = tab.label,
            color = color,
            fontSize = 10.5.sp,
            lineHeight = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.05.em,
            maxLines = 1,
        )
    }
}
