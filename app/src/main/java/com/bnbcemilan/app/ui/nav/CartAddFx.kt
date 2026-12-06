package com.bnbcemilan.app.ui.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.ui.components.rememberReducedMotion
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Aturan murni animasi "+N masuk keranjang" (bisa diuji tanpa UI). */
object CartFxRules {
    /** Titik awal (dp, relatif ke pusat tombol keranjang), bergilir: atas (hijau), kanan-atas (merah), kiri-atas (biru). */
    val SLOTS: List<Pair<Float, Float>> = listOf(0f to -62f, 50f to -44f, -50f to -44f)

    /** Jeda tanpa ketukan sebelum hasil akhir "+N" muncul di halaman keranjang. */
    const val BURST_IDLE_MS = 700L

    const val FLY_MS = 900
    const val SUMMARY_MS = 1250
    const val OUT_MS = 750

    fun slotFor(seq: Int): Int = ((seq % SLOTS.size) + SLOTS.size) % SLOTS.size

    fun delta(prev: Int, now: Int): Int = now - prev

    /** Hasil akhir hanya bila ditambah beberapa kali beruntun (satu kali cukup dengan "+1"-nya). */
    fun showsSummary(taps: Int): Boolean = taps >= 2

    /** Keadaan satu frame. [move]: 0 = di titik awal, 1 = sudah masuk ke pusat keranjang. [rise]: naik kecil (dp) saat tertahan. */
    data class Frame(val move: Float, val scale: Float, val alpha: Float, val rise: Float)

    private fun lerp(a: Float, b: Float, f: Float) = a + (b - a) * f
    private fun ease(x: Float) = FastOutSlowInEasing.transform(x.coerceIn(0f, 1f))

    /** Kebalikan "+N": "-N" muncul di keranjang lalu meluncur keluar ke titik awal sambil memudar. Tanpa hasil akhir. */
    fun frameOut(t: Float, reduced: Boolean): Frame {
        if (reduced) return frame(t, big = false, reduced = true)
        val inEnd = 0.2f
        val alpha = minOf(t / 0.12f, 1f, (1f - t) / 0.4f).coerceIn(0f, 1f)
        val scale = if (t < inEnd) lerp(0.5f, 1.15f, ease(t / inEnd)) else lerp(1.15f, 0.85f, ease((t - inEnd) / (1f - inEnd)))
        return Frame(move = 1f - ease(t), scale = scale, alpha = alpha, rise = 0f)
    }

    /** [t] 0..1 sepanjang animasi: muncul membesar -> tertahan -> meluncur mengecil masuk keranjang. */
    fun frame(t: Float, big: Boolean, reduced: Boolean): Frame {
        if (reduced) {
            // Tanpa gerak: hanya memudar masuk lalu keluar di tempat.
            val a = minOf(t / 0.2f, (1f - t) / 0.3f, 1f).coerceIn(0f, 1f)
            return Frame(move = 0f, scale = 1f, alpha = a, rise = 0f)
        }
        val popEnd = if (big) 0.20f else 0.24f
        val settleEnd = popEnd + 0.10f
        val holdEnd = if (big) 0.60f else 0.44f
        val peak = if (big) 1.45f else 1.2f
        val startScale = if (big) 0.2f else 0.4f
        return when {
            t < popEnd -> {
                val e = ease(t / popEnd)
                Frame(0f, lerp(startScale, peak, e), (e * 1.5f).coerceAtMost(1f), 0f)
            }
            t < settleEnd -> Frame(0f, lerp(peak, 1f, ease((t - popEnd) / (settleEnd - popEnd))), 1f, 0f)
            t < holdEnd -> Frame(0f, 1f, 1f, -3f * (t - settleEnd) / (holdEnd - settleEnd))
            else -> {
                val m = ease((t - holdEnd) / (1f - holdEnd))
                Frame(m, lerp(1f, 0.3f, m), 1f - ((m - 0.6f) / 0.4f).coerceIn(0f, 1f), -3f)
            }
        }
    }
}

private class Fly(val id: Int, val amount: Int, val slot: Int, val big: Boolean, val out: Boolean = false)

/**
 * Animasi "+N" oranye (tanpa latar) yang muncul di sekitar tombol keranjang lalu meluncur masuk ke dalamnya,
 * menggantikan angka di dalam keranjang. Dipicu tiap jumlah barang BERTAMBAH (tombol + di menu, di sheet produk,
 * dan di halaman keranjang). Pindah titik awal bergiliran: atas, kanan-atas, kiri-atas.
 *
 * [summarize] = true (halaman Keranjang): bila ditambah beberapa kali beruntun, setelah jeda singkat muncul
 * hasil akhirnya ("+N", lebih besar) lalu ikut masuk ke keranjang.
 * Berkurang: "-N" merah muncul di keranjang lalu meluncur keluar (tanpa hasil akhir). Hanya bila [cutToken] berubah,
 * yaitu pengguna menekan kurangi/hapus/kosongkan; keranjang yang dikosongkan otomatis (selesai checkout, produk habis) diam.
 * [ready] false = keranjang belum dimuat dari penyimpanan: perubahan jumlah saat itu bukan penambahan.
 */
@Composable
fun CartAddFx(count: Int, ready: Boolean, summarize: Boolean, cutToken: Int = 0, modifier: Modifier = Modifier) {
    val reduced = rememberReducedMotion()
    val flies = remember { mutableStateListOf<Fly>() }
    var prev by remember { mutableIntStateOf(count) }
    var seq by remember { mutableIntStateOf(0) }
    var nextId by remember { mutableIntStateOf(0) }
    var burstTotal by remember { mutableIntStateOf(0) }
    var burstTaps by remember { mutableIntStateOf(0) }
    var idleJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val summarizeNow by rememberUpdatedState(summarize)
    val cutTokenNow by rememberUpdatedState(cutToken)
    var seenCut by remember { mutableIntStateOf(cutToken) }

    fun spawn(amount: Int, big: Boolean, out: Boolean = false) {
        if (flies.size >= 8) flies.removeAt(0)
        val slot = if (big) 0 else CartFxRules.slotFor(seq++)
        flies.add(Fly(nextId++, amount, slot, big, out))
    }

    LaunchedEffect(count, ready) {
        if (!ready) {
            prev = count
            return@LaunchedEffect
        }
        val delta = CartFxRules.delta(prev, count)
        prev = count
        if (delta == 0) return@LaunchedEffect
        if (delta < 0) {
            // Berkurang: hasil akhir "+N" yang tertunda dibatalkan (jumlahnya sudah tidak sesuai).
            idleJob?.cancel()
            burstTotal = 0
            burstTaps = 0
            val byUser = cutTokenNow != seenCut
            seenCut = cutTokenNow
            if (byUser) spawn(-delta, big = false, out = true)
            return@LaunchedEffect
        }
        spawn(delta, big = false)
        if (summarizeNow) {
            burstTotal += delta
            burstTaps += 1
            idleJob?.cancel()
            idleJob = scope.launch {
                delay(CartFxRules.BURST_IDLE_MS)
                if (CartFxRules.showsSummary(burstTaps)) spawn(burstTotal, big = true)
                burstTotal = 0
                burstTaps = 0
            }
        }
    }

    // Tidak menangkap sentuhan: area di atas/sekitar keranjang tetap meneruskan ketukan.
    Box(modifier, contentAlignment = Alignment.Center) {
        flies.forEach { f -> key(f.id) { FlyText(f, reduced) { flies.remove(f) } } }
    }
}

@Composable
private fun FlyText(fly: Fly, reduced: Boolean, onDone: () -> Unit) {
    val p = remember { Animatable(0f) }
    val total = if (fly.big) CartFxRules.SUMMARY_MS else if (fly.out) CartFxRules.OUT_MS else CartFxRules.FLY_MS
    LaunchedEffect(Unit) {
        p.animateTo(1f, tween(total, easing = LinearEasing))
        onDone()
    }
    val (sx, sy0) = CartFxRules.SLOTS[fly.slot]
    val sy = if (fly.big) sy0 - 10f else sy0
    Text(
        text = (if (fly.out) "-" else "+") + fly.amount,
        color = if (fly.out) Color(0xFFB3261E) else BnbColors.Orange,
        fontSize = if (fly.big) 26.sp else 18.sp,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        softWrap = false,
        // Latar transparan; hanya cahaya krem tipis di tepi huruf supaya tetap terbaca di atas kartu menu.
        style = TextStyle(shadow = Shadow(Color(0xCCFFF8EE), Offset.Zero, 6f)),
        modifier = Modifier
            .wrapContentSize(unbounded = true)
            .graphicsLayer {
                val f = if (fly.out) CartFxRules.frameOut(p.value, reduced) else CartFxRules.frame(p.value, fly.big, reduced)
                val rest = 1f - f.move
                translationX = sx * rest * density
                translationY = (sy + f.rise) * rest * density
                scaleX = f.scale
                scaleY = f.scale
                alpha = f.alpha
            },
    )
}
