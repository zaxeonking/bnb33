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
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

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

    // ---- Easter egg gembok -------------------------------------------------------------
    val scope = rememberCoroutineScope()
    val reduced = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val fx = remember { LockFx() }

    var lockTaps by remember { mutableStateOf(0) }
    var lastLockTap by remember { mutableStateOf(0L) }
    var logoTaps by remember { mutableStateOf(0) }
    var lastLogoTap by remember { mutableStateOf(0L) }
    var msg by remember { mutableStateOf<String?>(null) }
    var msgId by remember { mutableStateOf(0) }
    var rainId by remember { mutableStateOf(0) }
    var sleeping by remember { mutableStateOf(false) }
    var keyActive by remember { mutableStateOf(false) }
    var fakeOpen by remember { mutableStateOf(false) }
    var lockBounds by remember { mutableStateOf(Rect.Zero) }
    var logoBounds by remember { mutableStateOf(Rect.Zero) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var layerSize by remember { mutableStateOf(IntSize.Zero) }
    val keyPos = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var keyXY by remember { mutableStateOf(Offset.Zero) }
    var fallJob by remember { mutableStateOf<Job?>(null) }
    val logoScale = remember { Animatable(1f) }
    val sleepAmt by animateFloatAsState(if (sleeping) 1f else 0f, tween(500), label = "logoSleep")

    fun say(text: String) { msg = text; msgId++ }
    fun wobble(amp: Float, dir: Float = 1f) {
        if (!reduced) scope.launch { fx.wobble(amp, dir) }
    }

    LaunchedEffect(msgId) {
        if (msgId > 0) {
            delay(2400)
            msg = null
        }
    }
    // 3. Tekan lama: gembok ngorok (Zzz + getar pelan), logo ikut tidur.
    LaunchedEffect(sleeping) {
        if (sleeping) {
            repeat(3) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                delay(1000)
            }
            sleeping = false
            say("Hoaam... 🥱")
        }
    }
    // 6. HP digoyang: gembok pusing.
    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var last = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val now = System.currentTimeMillis()
                if (now - last < 2500) return
                if (LockEggRules.isShake(e.values[0], e.values[1], e.values[2])) {
                    last = now
                    wobble(22f, if (e.values[0] >= 0f) 1f else -1f)
                    say("Pusing woy 🥴")
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sensor != null) sm?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm?.unregisterListener(listener) }
    }

    // 1 + 4. Ketuk gembok: goyang; ke-5 dan ke-6 ngomel; ke-7 hujan cemilan.
    fun onLockTap() {
        val now = System.currentTimeMillis()
        lockTaps = LockEggRules.nextCount(lockTaps, lastLockTap, now)
        lastLockTap = now
        wobble(8f + 2f * lockTaps.coerceAtMost(7))
        when (lockTaps) {
            LockEggRules.RAIN_AT -> {
                lockTaps = 0
                if (!reduced) rainId++
                say("Sabar ya, jam 6 kita buka lagi! 🍗")
            }
            LockEggRules.SCOLD_AT + 1 -> say("Jangan digedor, kami lagi tidur 🤫")
            LockEggRules.SCOLD_AT -> say("Eits, belum jam 6 😴")
        }
    }
    // 2. Ketuk lubang kunci: ada yang ngintip.
    fun onKeyholeTap() {
        if (fx.peek.value > 0.5f) {
            scope.launch {
                fx.blink.animateTo(1f, tween(90))
                fx.blink.animateTo(0f, tween(120))
            }
            say("Apa liat-liat? 👀")
        } else {
            fx.peekEyes(scope)
        }
    }
    // 5. Ketuk logo 3x: kunci jatuh. Seret ke gembok -> kebuka sebentar -> "boong".
    fun onLogoTap() {
        val now = System.currentTimeMillis()
        logoTaps = LockEggRules.nextCount(logoTaps, lastLogoTap, now)
        lastLogoTap = now
        scope.launch {
            logoScale.animateTo(0.88f, tween(70))
            logoScale.animateTo(1f, spring(dampingRatio = 0.4f))
        }
        if (logoTaps >= LockEggRules.KEY_AT && !keyActive && !fakeOpen) {
            logoTaps = 0
            keyActive = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            fallJob?.cancel()
            fallJob = scope.launch {
                val start = logoBounds.center - origin
                keyPos.snapTo(start)
                keyXY = start
                val rest = Offset(layerSize.width / 2f, layerSize.height - with(density) { 150.dp.toPx() })
                keyPos.animateTo(
                    rest,
                    if (reduced) tween(1) else spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow),
                ) { keyXY = value }
            }
        }
    }
    fun onKeyDrop() {
        val hit = lockBounds.inflate(with(density) { 24.dp.toPx() }).contains(keyXY + origin)
        if (hit) {
            keyActive = false
            scope.launch {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                fakeOpen = true
                delay(1300)
                say("Boong, masih tutup 😜")
                fakeOpen = false
                wobble(10f)
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                // Telan semua sentuhan supaya layar di bawah tidak bisa dipakai
                // (pass Final = setelah anak-anaknya, jadi ketukan easter egg tetap jalan).
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                    down.consume()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Final)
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
                    .onGloballyPositioned { logoBounds = it.boundsInRoot() }
                    .graphicsLayer {
                        val sc = logoScale.value * (1f + 0.03f * sleepAmt)
                        scaleX = sc
                        scaleY = sc
                        rotationZ = -7f * sleepAmt
                    }
                    .shadow(8.dp, logoShape, ambientColor = Color(0x40000000), spotColor = Color(0x40000000))
                    .background(BnbColors.Cream, logoShape)
                    .pointerInput(Unit) { detectTapGestures { onLogoTap() } }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = "BnB Cemilan",
                    contentScale = ContentScale.Fit,
                    alpha = 1f - 0.2f * sleepAmt,
                    modifier = Modifier.height(52.dp).aspectRatio(492f / 512f),
                )
                if (sleepAmt > 0.01f) {
                    Text(
                        "💤",
                        fontSize = 18.sp,
                        modifier = Modifier.align(Alignment.TopEnd).offset(8.dp, (-6).dp).alpha(sleepAmt),
                    )
                }
            }
            Box(Modifier.onGloballyPositioned { lockBounds = it.boundsInRoot() }) {
                LockIcon(
                    open = opening || fakeOpen,
                    fx = fx,
                    onBodyTap = { onLockTap() },
                    onKeyholeTap = { onKeyholeTap() },
                    onLongPress = { if (!sleeping) sleeping = true },
                )
                if (sleeping) SleepZzz(Modifier.align(Alignment.TopEnd).offset(18.dp, 0.dp))
            }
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

        // 4. Hujan cemilan
        SnackRain(rainId)

        // 5. Kunci yang jatuh dari logo (bisa diseret)
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned {
                    origin = it.positionInRoot()
                    layerSize = it.size
                },
        ) {
            if (keyActive) {
                val half = with(density) { 36.dp.toPx() }
                Box(
                    Modifier
                        .offset { IntOffset((keyXY.x - half).roundToInt(), (keyXY.y - half).roundToInt()) }
                        .size(72.dp)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                // Sentuh kunci = hentikan animasi jatuh, lalu ikuti jari.
                                fallJob?.cancel()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                do {
                                    val event = awaitPointerEvent()
                                    val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                                    val d = ch.position - ch.previousPosition
                                    if (d != Offset.Zero) keyXY += d
                                    ch.consume()
                                } while (ch.pressed)
                                onKeyDrop()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🔑", fontSize = 40.sp, modifier = Modifier.graphicsLayer { rotationZ = -25f })
                }
            }
        }

        // Gelembung pesan easter egg
        val bubble = msg ?: if (keyActive) "Seret kunci 🔑 ke gembok" else null
        val shown = remember { mutableStateOf("") }.also { if (bubble != null) it.value = bubble }
        AnimatedVisibility(
            visible = bubble != null,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
            enter = fadeIn(tween(200)) + slideInVertically { it / 2 },
            exit = fadeOut(tween(300)),
        ) {
            Text(
                shown.value,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(50))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            )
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
private fun LockIcon(
    open: Boolean,
    fx: LockFx,
    onBodyTap: () -> Unit,
    onKeyholeTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    val reduced = rememberReducedMotion()
    val lift = remember { Animatable(0f) }
    LaunchedEffect(open) {
        if (reduced) lift.snapTo(if (open) 1f else 0f)
        else lift.animateTo(if (open) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
    }
    val sway = if (reduced || open) {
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
            .graphicsLayer {
                translationY = -4.dp.toPx() * sway
                rotationZ = fx.rot.value
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = { onLongPress() },
                    onTap = { p ->
                        val dx = p.x - size.width / 2f
                        val dy = p.y - 74.dp.toPx() // pusat lubang kunci
                        val r = 24.dp.toPx()
                        if (dx * dx + dy * dy <= r * r) onKeyholeTap() else onBodyTap()
                    },
                )
            }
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

                // Mata yang ngintip dari lubang kunci.
                val pk = fx.peek.value
                if (pk > 0.01f) {
                    val cy = bodyTop + 27.dp.toPx()
                    val r = 6.5.dp.toPx() * pk
                    val ry = r * (1f - 0.9f * fx.blink.value)
                    for (side in floatArrayOf(-1f, 1f)) {
                        val cx = w / 2f + side * 7.dp.toPx()
                        drawOval(Color.White, Offset(cx - r, cy - ry), Size(2f * r, 2f * ry))
                        if (fx.blink.value < 0.6f) {
                            drawCircle(Color(0xFF222222), 2.6.dp.toPx() * pk, Offset(cx + fx.look.value * 2.5.dp.toPx(), cy))
                        }
                    }
                }
            }
        }
    }
}

/** Huruf "Z z z" melayang naik saat gembok tidur. */
@Composable
private fun SleepZzz(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "zzz")
    val v by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "zzzValue")
    Box(modifier.size(40.dp)) {
        for (i in 0..2) {
            val ph = (v + i / 3f) % 1f
            Text(
                "Z",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (14 + i * 4).sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .graphicsLayer {
                        translationY = -56.dp.toPx() * ph
                        translationX = 18.dp.toPx() * ph
                        alpha = sin(PI.toFloat() * ph)
                    },
            )
        }
    }
}

private class SnackDrop(val emoji: String, val x: Float, val delay: Float, val size: Int, val spin: Float)

/** Hujan emoji cemilan dari atas layar. [id] naik 1 = mulai hujan baru. */
@Composable
private fun SnackRain(id: Int) {
    if (id == 0) return
    key(id) {
        val progress = remember { Animatable(0f) }
        LaunchedEffect(Unit) { progress.animateTo(1f, tween(3200, easing = LinearEasing)) }
        val drops = remember {
            val emojis = listOf("🍗", "🌭", "🍟", "🥟", "🍪", "🍩", "🧋")
            List(26) {
                SnackDrop(
                    emoji = emojis.random(),
                    x = Random.nextFloat() * 0.92f + 0.02f,
                    delay = Random.nextFloat() * 0.5f,
                    size = Random.nextInt(24, 40),
                    spin = (Random.nextFloat() - 0.5f) * 720f,
                )
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            drops.forEach { d ->
                Text(
                    d.emoji,
                    fontSize = d.size.sp,
                    modifier = Modifier.graphicsLayer {
                        val tt = ((progress.value - d.delay) / (1f - d.delay)).coerceIn(0f, 1f)
                        translationX = d.x * w
                        translationY = -60.dp.toPx() + tt * (h + 120.dp.toPx())
                        rotationZ = d.spin * tt
                    },
                )
            }
        }
    }
}

/** Animasi gembok untuk easter egg: goyang, mata ngintip, kedip. */
@Stable
private class LockFx {
    val rot = Animatable(0f)
    val peek = Animatable(0f)
    val look = Animatable(0f)
    val blink = Animatable(0f)
    private var peekJob: Job? = null

    suspend fun wobble(amp: Float, dir: Float = 1f) {
        for (d in floatArrayOf(-1f, 1f, -0.7f, 0.7f, -0.4f, 0.4f, 0f)) {
            rot.animateTo(d * amp * dir, tween(60))
        }
    }

    fun peekEyes(scope: CoroutineScope) {
        peekJob?.cancel()
        peekJob = scope.launch {
            peek.animateTo(1f, spring(dampingRatio = 0.5f))
            look.animateTo(-1f, tween(250))
            look.animateTo(1f, tween(400))
            look.animateTo(0f, tween(250))
            delay(900)
            peek.animateTo(0f, tween(200))
        }
    }
}

/** Aturan murni easter egg (supaya bisa dites tanpa UI). */
internal object LockEggRules {
    const val GAP_MS = 1800L
    const val KEY_AT = 3
    const val SCOLD_AT = 5
    const val RAIN_AT = 7
    const val SHAKE_THRESHOLD = 22f

    /** Ketukan beruntun: jeda lebih dari [GAP_MS] memulai hitungan dari 1 lagi. */
    fun nextCount(prev: Int, lastMs: Long, nowMs: Long): Int =
        if (prev <= 0 || nowMs - lastMs > GAP_MS) 1 else prev + 1

    /** Besar percepatan (m/s², sudah termasuk gravitasi ±9,8) di atas ambang = HP digoyang. */
    fun isShake(x: Float, y: Float, z: Float): Boolean =
        kotlin.math.sqrt(x * x + y * y + z * z) > SHAKE_THRESHOLD
}
