package com.bnbcemilan.app.ui.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.State
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.bnbcemilan.app.ui.components.rememberReducedMotion
import com.bnbcemilan.app.ui.glass.GlassBackdrop
import com.bnbcemilan.app.ui.glass.drawGlassBubble
import com.bnbcemilan.app.ui.glass.glassPanel
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors

private val DockHeight = 64.dp

/** Bagian tombol tengah yang menonjol di atas bar. */
private val Protrude = 18.dp
private val CenterDia = 58.dp
private val CenterRing = 5.dp
private val HeaderGold = Color(0xFFFFD08A)
/** Warna bayangan cekungan (oranye sangat tua) dan isi ikon yang "masuk" (krem hangat, sedikit redup). */
private val DeepShade = Color(0xFF5A2D00)
private val IconInset = Color(0xFFFFF1DC)

/**
 * Ruang dari tepi bawah (di atas bilah navigasi sistem) sampai puncak tombol tengah yang menonjol:
 * tinggi bar + bagian menonjol + jarak bawah bar di AppRoot (12 dp) + celah 8 dp. Dipakai layar
 * (isi scroll dan footer) supaya tidak tertutup bar maupun tombol Keranjang yang menonjol.
 */
val TabBarSpace: Dp = DockHeight + Protrude + 12.dp + 8.dp

private fun AppTab.icon(): ImageVector = when (this) {
    AppTab.HOME -> BnbIcons.Home
    AppTab.MENU -> BnbIcons.Menu
    AppTab.CART -> BnbIcons.Cart
    AppTab.ORDERS -> BnbIcons.Orders
    AppTab.PROFILE -> BnbIcons.User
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
    /** false = keranjang belum dimuat dari penyimpanan (perubahan jumlah saat itu bukan penambahan, tanpa animasi +N). */
    cartReady: Boolean = true,
    /** Naik tiap pengguna menekan kurangi/hapus/kosongkan di keranjang (memicu animasi "-N"). */
    cartCutToken: Int = 0,
    modifier: Modifier = Modifier,
) {
    val tabs = AppTab.entries
    val reduced = rememberReducedMotion()
    val shape = RoundedCornerShape(26.dp)
    // Tab yang sedang ditekan/ditahan (-1 = tidak ada): ikonnya ikut terangkat walau tidak digeser.
    var pressedIndex by remember { mutableIntStateOf(-1) }
    // Label tab tidak ikut membesar di atas 1,3x supaya "KERANJANG" tetap muat.
    val base = LocalDensity.current
    val capped = Density(base.density, base.fontScale.coerceAtMost(1.3f))
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)

    CompositionLocalProvider(LocalDensity provides capped) {
        // Wadah setinggi bar + bagian tombol tengah yang menonjol. Wadah sendiri tidak menangkap sentuhan,
        // jadi area kosong di atas bar tetap meneruskan sentuhan ke isi halaman.
        Box(modifier = modifier.height(DockHeight + Protrude)) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(DockHeight)
                    .shadow(14.dp, shape, clip = false, ambientColor = Color(0x402D2D2D), spotColor = Color(0x402D2D2D))
                    .glassPanel(backdrop, shape)
                    .border(1.dp, Color.White.copy(alpha = 0.7f), shape),
            )
            BoxWithConstraints(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(DockHeight)
                    .padding(horizontal = 6.dp),
            ) {
                val density = LocalDensity.current
                val itemWidth = maxWidth / tabs.size
                val itemPx = with(density) { itemWidth.toPx() }
                val index = tabs.indexOf(selected)
                val spec: AnimationSpec<Float> =
                    if (reduced) snap() else tween(TabDrag.ANIM_MS, easing = SettleEasing)

                // Posisi indikator (px). Saat jari menggeser, nilainya dihitung dari dragStart, dragFinger, dan catchUp.
                val blob = remember { Animatable(index * itemPx) }
                var dragging by remember { mutableStateOf(false) }
                // Saat digeser: indikator meluncur dari posisi awal (dragStart) ke bawah jari (dragFinger), lalu menempel ke jari.
                var dragStart by remember { mutableFloatStateOf(0f) }
                var dragFinger by remember { mutableFloatStateOf(0f) }
                val catchUp = remember { Animatable(1f) }
                // Coroutine "mulai geser" dilacak supaya tidak sempat menyalakan dragging=true SETELAH jari diangkat
                // (balapan yang membuat indikator nyangkut di posisi geser dan tak pernah kembali).
                var startJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
                val blobPx = if (dragging) dragStart + (dragFinger - dragStart) * catchUp.value else blob.value

                // Pindah tab lewat ketukan / tombol Kembali / notifikasi: indikator meluncur ke sana.
                LaunchedEffect(index, itemPx, dragging) {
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
                                pressedIndex = (down.position.x / itemPx).toInt().coerceIn(0, tabs.size - 1)
                                val tracker = VelocityTracker()
                                tracker.addPosition(down.uptimeMillis, down.position)
                                val startX = down.position.x
                                val startY = down.position.y
                                val startBlob = blob.value
                                val startTab = TabDrag.tabAt(startBlob, itemPx, tabs.size)
                                val pressedTab = pressedIndex
                                // Jari mendarat di tab lain dari yang aktif: indikator meluncur ke jari dulu, baru mengikuti.
                                val grabsOther = pressedTab != startTab
                                val maxBlob = itemPx * (tabs.size - 1)
                                fun fingerBlob(x: Float, dx: Float): Float =
                                    if (grabsOther) (x - itemPx / 2f).coerceIn(0f, maxBlob)
                                    else TabDrag.clampBlob(startBlob, dx, itemPx, tabs.size)
                                var locked = false
                                var hovered = TabDrag.tabAt(startBlob, itemPx, tabs.size)
                                var lastDx = 0f
                                var lastBlob = startBlob
                                var released = false

                                try {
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
                                                pressedIndex = -1
                                                dragStart = startBlob
                                                dragFinger = fingerBlob(change.position.x, dx)
                                                startJob?.cancel()
                                                startJob = scope.launch {
                                                    blob.stop()
                                                    catchUp.snapTo(if (grabsOther) 0f else 1f)
                                                    dragging = true
                                                    if (grabsOther) catchUp.animateTo(1f, if (reduced) snap() else tween(160, easing = FastOutSlowInEasing))
                                                }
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
                                        dragFinger = fingerBlob(change.position.x, dx)
                                        lastBlob = dragStart + (dragFinger - dragStart) * catchUp.value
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
                                                startIndex = if (grabsOther) pressedTab else startTab,
                                                blobPx = lastBlob,
                                                dx = dxDp,
                                                velocity = dpPerMs,
                                                itemWidth = itemPx,
                                                screenWidthDp = screenWidthDp,
                                                count = tabs.size,
                                            )
                                            val from = lastBlob
                                            released = true
                                            startJob?.cancel()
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
                                } finally {
                                    pressedIndex = -1
                                    // Gestur berakhir tanpa jari diangkat normal (dibatalkan, tab berpindah, composable
                                    // dibangun ulang): lepaskan mode geser dan kembalikan indikator ke tab aktif.
                                    if (locked && !released) {
                                        val from = lastBlob
                                        startJob?.cancel()
                                        scope.launch {
                                            blob.snapTo(from)
                                            dragging = false
                                            val goal = tabs.indexOf(currentSelected) * itemPx
                                            blob.animateTo(goal, spec)
                                        }
                                    }
                                }
                            }
                        },
                ) {
                    // Indikator aktif: kotak membulat (melar sedikit saat digeser, seperti tetesan cair).
                    // Memudar saat melintasi tombol tengah karena tombol itu punya tanda aktifnya sendiri.
                    val blobW = minOf(itemWidth - 4.dp, 60.dp)
                    val blobH = 52.dp
                    val blobWpx = with(density) { blobW.toPx() }
                    val blobHpx = with(density) { blobH.toPx() }
                    val barPx = with(density) { DockHeight.toPx() }
                    val centerNear = TabDrag.proximity(blobPx, itemPx, CENTER_INDEX)
                    Box(
                        Modifier
                            .offset { IntOffset((blobPx + (itemPx - blobWpx) / 2f).roundToInt(), ((barPx - blobHpx) / 2f).roundToInt()) }
                            .size(blobW, blobH)
                            .graphicsLayer {
                                scaleX = (1f + 0.12f * lift) * (1f - 0.35f * centerNear)
                                scaleY = (1f - 0.06f * lift) * (1f - 0.35f * centerNear)
                                alpha = 1f - centerNear
                            }
                            .shadow(4.dp, RoundedCornerShape(18.dp), clip = false, ambientColor = Color(0x2A5A6B3A), spotColor = Color(0x2A5A6B3A))
                            .clip(RoundedCornerShape(18.dp))
                            // Kaca bening: dasar hijau tipis + sorot putih dari atas, sehingga isi di belakang bar tetap tampak.
                            .background(BnbColors.Olive.copy(alpha = 0.16f))
                            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.10f))))
                            .border(
                                1.2.dp,
                                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.9f), BnbColors.Olive.copy(alpha = 0.45f))),
                                RoundedCornerShape(18.dp),
                            )
                    )

                    Row(Modifier.fillMaxSize()) {
                        tabs.forEachIndexed { i, tab ->
                            if (tab == AppTab.CART) {
                                CenterTabItem(
                                    isSelected = tab == selected,
                                    proximity = TabDrag.proximity(blobPx, itemPx, i),
                                    lift = lift,
                                    pressed = pressedIndex == i,
                                    badge = cartCount,
                                    onClick = { onSelect(tab) },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                TabItem(
                                    tab = tab,
                                    isSelected = tab == selected,
                                    proximity = TabDrag.proximity(blobPx, itemPx, i),
                                    lift = lift,
                                    pressed = pressedIndex == i,
                                    onClick = { onSelect(tab) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
            // Bagian tombol tengah yang menonjol di atas bar: area ketuk sendiri (bentuk lingkaran),
            // di luar area geser bar supaya tidak menghalangi isi halaman di sekitarnya.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .size(CenterDia, Protrude)
                    .clip(GenericShape { size, _ -> addOval(Rect(0f, 0f, size.width, size.width)) })
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                pressedIndex = CENTER_INDEX
                                try { tryAwaitRelease() } finally { pressedIndex = -1 }
                            },
                            onTap = { currentOnSelect(AppTab.CART) },
                        )
                    },
            )
            // Animasi "+N" masuk keranjang: paling atas (digambar di atas bar & tombol), tidak menangkap sentuhan.
            CartAddFx(
                count = cartCount,
                ready = cartReady,
                summarize = selected == AppTab.CART,
                cutToken = cartCutToken,
                modifier = Modifier.align(Alignment.TopCenter).size(CenterDia),
            )
        }
    }
}

/** Tab ke-3 (Keranjang) selalu di tengah. */
private const val CENTER_INDEX = 2

/** Percepatan lembut dengan sedikit melampaui tujuan lalu mengendap (rasa "cair"). */
private val SettleEasing = CubicBezierEasing(0.22f, 1.25f, 0.36f, 1f)

/** Tab samping: ikon saja; yang aktif (di bawah indikator) ikonnya naik sedikit dan labelnya muncul di dalam kotak. */
@Composable
private fun TabItem(
    tab: AppTab,
    isSelected: Boolean,
    /** 1 bila indikator tepat di tab ini, 0 bila sejauh satu tab atau lebih (mengikuti indikator). */
    proximity: Float,
    /** 0..1: seberapa "terangkat" ikon saat jari menggeser. */
    lift: Float,
    /** true bila jari sedang menekan/menahan tab ini (tanpa geser). */
    pressed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = rememberReducedMotion()
    val pressAmt by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = if (reduced) snap() else spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "tabPress",
    )
    // Terangkat karena digeser (lift x proximity) atau karena ditekan/ditahan (pressAmt).
    val raise = maxOf(lift * proximity, pressAmt)
    val near = maxOf(proximity, pressAmt)
    // Hijau tua di atas pil kaca; saat terangkat keluar dari pil (di atas gelembung putih) hijau olive.
    val iconColor = lerp(lerp(BnbColors.Brown, BnbColors.OliveDeep, proximity), BnbColors.Olive, raise)
    val description = tab.label.lowercase().replaceFirstChar { it.uppercase() }
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick)
            .semantics {
                this.selected = isSelected
                contentDescription = description
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    // Ikon aktif naik sedikit memberi ruang label; saat digeser/ditahan naik keluar dari bar (tanpa clip).
                    val grow = 0.10f * near + 0.22f * raise
                    scaleX = 1f + grow
                    scaleY = 1f + grow
                    translationY = -(6.dp.toPx() * proximity) - (14.dp.toPx() * raise)
                }
                // Gelembung kaca kecil di belakang ikon yang terangkat; ikut transformasi di atas.
                .drawBehind { drawGlassBubble(raise) },
        ) {
            Icon(
                imageVector = tab.icon(),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = tab.label,
            color = BnbColors.OliveDeep,
            fontSize = 9.5.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.03.em,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .wrapContentWidth(unbounded = true)
                .offset(y = 14.dp)
                .graphicsLayer { alpha = (proximity * (1f - raise)).coerceIn(0f, 1f) },
        )
    }
}

/**
 * Tab tengah (Keranjang): tombol bulat besar yang menonjol di atas bar. Saat dipilih (indikator tiba di
 * sini) tombol membesar sedikit dengan pegas, cincinnya menyala dengan busur cahaya yang berputar, dan
 * labelnya menebal. Saat ditekan tombol mengecil.
 */
@Composable
private fun CenterTabItem(
    isSelected: Boolean,
    /** 1 bila indikator tepat di tab ini; dipakai sebagai "seberapa aktif" supaya animasi ikut meluncurnya indikator. */
    proximity: Float,
    lift: Float,
    pressed: Boolean,
    badge: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = rememberReducedMotion()
    val pressAmt by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = if (reduced) snap() else spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "centerPress",
    )
    val hl = proximity.coerceIn(0f, 1f)
    // Busur cahaya berputar saat aktif ATAU saat indikator geser sedang berada di atasnya (jari belum dilepas).
    // Pakai Animatable supaya berhenti/lanjut dari sudut terakhir, tanpa lompatan.
    val angle = remember { Animatable(-60f) }
    val spinning = !reduced && (isSelected || hl > 0.5f)
    LaunchedEffect(spinning) {
        if (spinning) {
            while (true) {
                angle.snapTo(angle.value % 360f)
                angle.animateTo(angle.value + 360f, tween(2600, easing = LinearEasing))
            }
        }
    }
    val labelColor = lerp(BnbColors.Brown, BnbColors.OliveDeep, hl)
    val description = if (badge > 0) "Keranjang, $badge item" else "Keranjang"
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick)
            .semantics {
                this.selected = isSelected
                contentDescription = description
            },
    ) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = -Protrude)
                .size(CenterDia)
                .graphicsLayer {
                    val s = (1f - 0.10f * pressAmt) * (1f + 0.08f * hl + 0.04f * lift * hl)
                    scaleX = s
                    scaleY = s
                    translationY = -3.dp.toPx() * hl
                }
                // Cahaya oranye di belakang tombol saat aktif.
                .drawBehind {
                    if (hl > 0.01f) {
                        val r = size.minDimension * 0.85f
                        drawCircle(
                            Brush.radialGradient(
                                0.55f to BnbColors.Orange.copy(alpha = 0.17f * hl),
                                1f to Color.Transparent,
                                center = center, radius = r,
                            ),
                            radius = r,
                        )
                    }
                }
                .shadow(8.dp, CircleShape, clip = false, ambientColor = Color(0x552D2D2D), spotColor = Color(0x552D2D2D))
                .background(BnbColors.Cream, CircleShape)
                .drawWithContent {
                    drawContent()
                    // Cincin menyala: garis tipis penuh + busur "komet" yang berputar.
                    if (hl > 0.01f) {
                        val stroke = 2.6.dp.toPx()
                        val r = size.minDimension / 2f - 2.6.dp.toPx()
                        drawCircle(
                            HeaderGold.copy(alpha = 0.35f * hl), radius = r,
                            style = Stroke(width = 1.2.dp.toPx()),
                        )
                        rotate(angle.value) {
                            drawCircle(
                                Brush.sweepGradient(
                                    0f to Color.Transparent,
                                    0.55f to Color.Transparent,
                                    1f to BnbColors.Orange.copy(alpha = hl),
                                ),
                                radius = r,
                                style = Stroke(width = stroke, cap = StrokeCap.Round),
                            )
                        }
                    }
                }
                .padding(CenterRing),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(BnbColors.Orange, BnbColors.OrangeDeep)))
                    // Bayangan dalam: tepi lingkaran menggelap, sedikit lebih kuat di atas, seperti cekungan.
                    .drawWithContent {
                        drawContent()
                        drawCircle(
                            Brush.radialGradient(
                                0.62f to Color.Transparent,
                                1f to DeepShade.copy(alpha = 0.42f),
                                center = Offset(size.width / 2f, size.height * 0.58f),
                                radius = size.minDimension * 0.62f,
                            ),
                        )
                    }
                    // Border cekung: gelap di atas, terang di bawah (kebalikan border timbul).
                    .border(
                        2.dp,
                        Brush.verticalGradient(listOf(DeepShade.copy(alpha = 0.7f), Color.White.copy(alpha = 0.45f))),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // Ikon keranjang terpahat masuk: tepi atas-kiri gelap, tepi bawah-kanan terang.
                val cart = BnbIcons.Cart
                Icon(cart, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(26.dp).offset(0.9.dp, 0.9.dp))
                Icon(cart, null, tint = DeepShade.copy(alpha = 0.75f), modifier = Modifier.size(26.dp).offset((-0.9).dp, (-0.9).dp))
                Icon(cart, null, tint = IconInset, modifier = Modifier.size(26.dp))
                // Angka jumlah tidak lagi ditampilkan di keranjang: penambahan ditandai animasi "+N" (lihat CartAddFx).
            }
        }
        Text(
            text = AppTab.CART.label,
            color = labelColor,
            fontSize = 9.5.sp,
            lineHeight = 10.sp,
            fontWeight = if (hl > 0.5f) FontWeight.ExtraBold else FontWeight.Bold,
            letterSpacing = 0.03.em,
            maxLines = 1,
            softWrap = false,   // jangan pecah "KERANJANG" jadi "KERANJAN" + "G" bila slot sempit
            modifier = Modifier.align(Alignment.BottomCenter).wrapContentWidth(unbounded = true).padding(bottom = 7.dp),
        )
    }
}
