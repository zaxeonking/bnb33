package com.bnbcemilan.app.ui.tabs

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.bnbcemilan.app.ui.components.rememberReducedMotion
import kotlin.math.PI
import kotlin.math.sin

/**
 * Ilustrasi pemandangan Jepang (Gunung Fuji, gerbang torii, pagoda, awan, bukit, kelopak sakura) yang
 * digambar dengan Canvas: vektor murni, tanpa aset gambar / dependency baru.
 *
 * Animasi PARALAKS: ilustrasi dipecah jadi beberapa lapisan (langit, awan, Fuji, bukit jauh + torii,
 * bukit dekat + pohon, kelopak). Tiap lapisan hanya digeser lewat graphicsLayer sesuai posisi gulir,
 * dengan faktor berbeda: makin jauh makin lambat. Isi lapisan digambar sekali lalu di-cache GPU, jadi
 * menggulir tidak memicu recomposition maupun gambar ulang. Ditambah gerak ringan yang berjalan sendiri
 * (awan melayang pelan, kelopak sakura berjatuhan). Semuanya mati bila animasi sistem dimatikan
 * ([rememberReducedMotion]) dan tampilan kembali statis seperti sebelumnya.
 */

/** Palet halaman Tim Pengembang (lokal, tidak mengubah tema global aplikasi). */
internal object DevPalette {
    val Olive = Color(0xFF607A35)
    val SoftGreen = Color(0xFF91A86A)
    val Background = Color(0xFFF7F6F0)
    val Surface = Color(0xFFFFFFFF)
    val Text = Color(0xFF292929)
    val TextMuted = Color(0xFF858585)
    val Accent = Color(0xFFE58A16)
}

private val SkyTop = Color(0xFFCFE0EA)
private val SkyMid = Color(0xFFE4EEEC)
private val FujiDark = Color(0xFF8CA6C2)
private val FujiLight = Color(0xFFBCCDDF)
private val Snow = Color(0xFFFFFFFF)
private val ToriiRed = Color(0xFFC4472E)
private val ToriiDark = Color(0xFF3A3636)
private val HillFar = Color(0xFFB4C6A9)
private val HillMid = Color(0xFF93AC82)
private val TreeDark = Color(0xFF5F7C48)
private val TreeLight = Color(0xFF7B9961)
private val Petal = Color(0xFFF3BCC6)
private val PagodaRoof = Color(0xFF5E6F58)
private val PagodaBody = Color(0xFFEDE7D6)


// ---------------------------------------------------------------------------------------------
// Gerak
// ---------------------------------------------------------------------------------------------

/** Faktor paralaks header (x gulir). Positif = tertinggal di belakang isi (jauh); negatif = lebih cepat dari isi (dekat). */
private const val HEADER_SKY = 0.55f
private const val HEADER_CLOUDS = 0.45f
private const val HEADER_FUJI = 0.35f
private const val HEADER_FAR = 0.22f
private const val HEADER_NEAR = 0.10f
private const val HEADER_PETALS = -0.15f

/** Satu putaran kelopak jatuh (ms). Harus bulat-berulang: kecepatan & goyangan kelopak adalah kelipatan bulat. */
private const val PETAL_LOOP_MS = 18_000

/** Awan melayang bolak-balik pelan: -1..1 (dikali sedikit lebar layar saat dipakai). */
@Composable
private fun rememberCloudDrift(): State<Float> {
    val reduced = rememberReducedMotion()
    if (reduced) return remember { mutableStateOf(0f) }
    val t = rememberInfiniteTransition(label = "cloudDrift")
    return t.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cloudDriftValue",
    )
}

/** Fase jatuh kelopak 0..1 yang berulang mulus. */
@Composable
private fun rememberPetalPhase(): State<Float> {
    val reduced = rememberReducedMotion()
    if (reduced) return remember { mutableStateOf(0f) }
    val t = rememberInfiniteTransition(label = "petalFall")
    return t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(PETAL_LOOP_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "petalFallValue",
    )
}

/**
 * Kelopak yang jatuh. [x] / [y0]: posisi awal (0..1 dari lebar/tinggi), [loops]: berapa kali turun per
 * putaran, [sway] & [cycles]: lebar dan jumlah ayunan kiri-kanan, [seed]: pergeseran fase agar tak serempak.
 */
private class PetalSpec(
    val x: Float, val y0: Float, val deg: Float,
    val loops: Int, val sway: Float, val cycles: Int, val seed: Float,
)

private val HeaderPetals = listOf(
    PetalSpec(0.07f, 0.30f, 30f, 1, 0.025f, 2, 0.00f),
    PetalSpec(0.30f, 0.50f, -20f, 1, 0.030f, 3, 0.35f),
    PetalSpec(0.62f, 0.18f, 50f, 2, 0.020f, 2, 0.70f),
    PetalSpec(0.93f, 0.42f, 10f, 1, 0.028f, 2, 0.15f),
    PetalSpec(0.48f, 0.72f, -40f, 1, 0.024f, 3, 0.55f),
    PetalSpec(0.16f, 0.64f, 25f, 2, 0.026f, 2, 0.90f),
)

private val FooterPetals = listOf(
    PetalSpec(0.08f, 0.28f, 20f, 1, 0.025f, 2, 0.10f),
    PetalSpec(0.30f, 0.55f, -30f, 1, 0.030f, 3, 0.45f),
    PetalSpec(0.72f, 0.30f, 40f, 1, 0.022f, 2, 0.80f),
    PetalSpec(0.90f, 0.55f, 0f, 1, 0.028f, 2, 0.25f),
    PetalSpec(0.55f, 0.20f, -15f, 2, 0.024f, 3, 0.60f),
)

/**
 * Menggambar kelopak pada fase [phase]. Turun dari sedikit di atas sampai sedikit di bawah area, berputar
 * pelan, memudar di kedua ujung supaya muncul/hilang tanpa sentakan. Fase 0 = pose awal yang hampir sama
 * dengan versi statis lama.
 */
private fun DrawScope.fallingPetals(phase: Float, specs: List<PetalSpec>) {
    val w = size.width
    val h = size.height
    val pw = w * 0.022f
    val twoPi = (2.0 * PI).toFloat()
    for (s in specs) {
        val t = (s.y0 + phase * s.loops) % 1f
        val c = Offset(
            x = w * s.x + sin(twoPi * (phase * s.cycles + s.seed)) * w * s.sway,
            y = h * (-0.10f + 1.20f * t),
        )
        val fade = sin(PI.toFloat() * t).coerceIn(0f, 1f)
        rotate(s.deg + phase * 360f * s.loops, c) {
            drawOval(Petal.copy(alpha = 0.85f * fade), Offset(c.x - pw, c.y - pw * 0.55f), Size(pw * 2f, pw * 1.1f))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Header
// ---------------------------------------------------------------------------------------------

/**
 * Header: langit, awan, Fuji, torii, bukit & pepohonan. Tinggi bebas; elemen utama di sisi kanan, teks di kiri.
 *
 * @param scroll posisi gulir halaman (px), dibaca di dalam graphicsLayer sehingga tidak memicu recomposition.
 */
@Composable
fun DeveloperHeaderArt(modifier: Modifier = Modifier, scroll: () -> Int = { 0 }) {
    val reduced = rememberReducedMotion()
    val k = if (reduced) 0f else 1f
    val drift = rememberCloudDrift()
    val phase = rememberPetalPhase()

    // Dipotong ke kotak header: lapisan yang bergeser tidak menimpa konten di bawahnya.
    Box(modifier.fillMaxSize().clipToBounds()) {
        // 1. Langit (paling jauh).
        Canvas(Modifier.fillMaxSize().graphicsLayer { translationY = scroll() * HEADER_SKY * k }) {
            drawRect(Brush.verticalGradient(listOf(SkyTop, SkyMid, DevPalette.Background), startY = 0f, endY = size.height))
        }

        // 2. Awan: ikut paralaks dan melayang pelan ke kiri-kanan.
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                translationY = scroll() * HEADER_CLOUDS * k
                translationX = drift.value * size.width * 0.035f
            },
        ) {
            val w = size.width
            val h = size.height
            cloud(w * 0.20f, h * 0.20f, w * 0.20f, 0.95f)
            cloud(w * 0.52f, h * 0.10f, w * 0.12f, 0.8f)
            cloud(w * 0.93f, h * 0.15f, w * 0.17f, 0.9f)
        }

        // 3. Gunung Fuji + tabir putih di kiri (bergerak bersama Fuji supaya judul tetap terbaca).
        Canvas(Modifier.fillMaxSize().graphicsLayer { translationY = scroll() * HEADER_FUJI * k }) {
            val w = size.width
            val h = size.height
            // Lereng melengkung, puncak datar kecil, tudung salju bergerigi.
            val baseY = h * 0.90f
            val peakY = h * 0.21f
            val l0 = Offset(w * 0.40f, baseY); val lc = Offset(w * 0.63f, h * 0.52f); val l1 = Offset(w * 0.745f, peakY)
            val r0 = Offset(w * 0.855f, peakY); val rc = Offset(w * 0.97f, h * 0.52f); val r1 = Offset(w * 1.22f, baseY)
            val body = Path().apply {
                moveTo(l0.x, l0.y)
                quad(l0, lc, l1)
                lineTo(r0.x, r0.y)
                quad(r0, rc, r1)
                close()
            }
            drawPath(body, Brush.verticalGradient(listOf(FujiDark, FujiLight), startY = peakY, endY = baseY))
            val a = quadAt(l0, lc, l1, 0.76f)
            val b = quadAt(r0, rc, r1, 0.24f)
            val snow = Path().apply {
                moveTo(a.x, a.y)
                lineTo(l1.x, l1.y)
                lineTo(r0.x, r0.y)
                lineTo(b.x, b.y)
                val dx = b.x - a.x
                // Tepi bawah salju yang bergerigi, dari kanan ke kiri.
                lineTo(a.x + dx * 0.80f, b.y + h * 0.045f)
                lineTo(a.x + dx * 0.66f, b.y - h * 0.002f)
                lineTo(a.x + dx * 0.50f, b.y + h * 0.060f)
                lineTo(a.x + dx * 0.34f, a.y + h * 0.008f)
                lineTo(a.x + dx * 0.18f, a.y + h * 0.045f)
                close()
            }
            drawPath(snow, Snow)
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.40f), Color.Transparent),
                    startX = 0f, endX = w * 0.78f,
                ),
                size = Size(w, h),
            )
        }

        // 4. Bukit jauh + torii.
        Canvas(Modifier.fillMaxSize().graphicsLayer { translationY = scroll() * HEADER_FAR * k }) {
            val w = size.width
            val h = size.height
            drawPath(hills(w, h * 0.80f, h * 0.05f, 0.0f, 1.6f), HillFar)
            torii(cx = w * 0.875f, topY = h * 0.57f, baseY = h * 0.84f, scale = w)
        }

        // 5. Bukit dekat + pepohonan di sudut (hampir menempel pada isi halaman).
        Canvas(Modifier.fillMaxSize().graphicsLayer { translationY = scroll() * HEADER_NEAR * k }) {
            val w = size.width
            val h = size.height
            drawPath(hills(w, h * 0.88f, h * 0.05f, 1.3f, 1.1f), HillMid)
            treeCluster(w * 0.06f, h * 0.93f, w * 0.20f, h)
            treeCluster(w * 0.98f, h * 0.95f, w * 0.17f, h)
        }

        // 6. Kelopak sakura (paling dekat): jatuh sendiri dan bergeser lebih cepat dari isi saat menggulir.
        Canvas(Modifier.fillMaxSize().graphicsLayer { translationY = scroll() * HEADER_PETALS * k }) {
            fallingPetals(phase.value, HeaderPetals)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Footer
// ---------------------------------------------------------------------------------------------

/**
 * Footer: bukit berlapis, pagoda di kiri, pepohonan, kelopak sakura. Bagian atas transparan agar menyatu dengan latar.
 *
 * @param fromBottom sisa gulir ke dasar halaman (px, 0 = sudah di dasar). Saat footer mendekat, bukit jauh
 *   naik lebih lambat daripada bukit dekat, jadi lapisan "terangkat" ke posisinya.
 */
@Composable
fun DeveloperFooterArt(modifier: Modifier = Modifier, fromBottom: () -> Int = { 0 }) {
    val reduced = rememberReducedMotion()
    val k = if (reduced) 0f else 1f
    val phase = rememberPetalPhase()
    val range = with(LocalDensity.current) { 260.dp.toPx() }

    Box(modifier.fillMaxSize().clipToBounds()) {
        // Bukit jauh: paling lambat.
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                translationY = fromBottom().toFloat().coerceIn(0f, range) * 0.30f * k
            },
        ) {
            drawPath(hills(size.width, size.height * 0.50f, size.height * 0.10f, 0.5f, 1.3f), HillFar.copy(alpha = 0.55f))
        }

        // Bukit tengah + pagoda.
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                translationY = fromBottom().toFloat().coerceIn(0f, range) * 0.15f * k
            },
        ) {
            val w = size.width
            val h = size.height
            drawPath(hills(w, h * 0.70f, h * 0.08f, 2.0f, 1.0f), HillMid)
            pagoda(cx = w * 0.15f, baseY = h * 0.80f, unit = h * 0.16f)
        }

        // Pepohonan menempel pada halaman (tanpa geseran), kelopak jatuh di atasnya.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            treeCluster(w * 0.02f, h * 1.02f, w * 0.22f, h)
            treeCluster(w * 0.97f, h * 1.02f, w * 0.20f, h)
            treeCluster(w * 0.42f, h * 1.06f, w * 0.14f, h)
            fallingPetals(phase.value, FooterPetals)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Bentuk dasar
// ---------------------------------------------------------------------------------------------

/** Kurva kuadratik dari p0 (titik sekarang) lewat kontrol c ke p1, ditulis sebagai kubik agar tak bergantung versi API. */
private fun Path.quad(p0: Offset, c: Offset, p1: Offset) {
    cubicTo(
        p0.x + (c.x - p0.x) * 2f / 3f, p0.y + (c.y - p0.y) * 2f / 3f,
        p1.x + (c.x - p1.x) * 2f / 3f, p1.y + (c.y - p1.y) * 2f / 3f,
        p1.x, p1.y,
    )
}

private fun quadAt(p0: Offset, c: Offset, p1: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        u * u * p0.x + 2f * u * t * c.x + t * t * p1.x,
        u * u * p0.y + 2f * u * t * c.y + t * t * p1.y,
    )
}

private fun DrawScope.cloud(cx: Float, cy: Float, width: Float, alpha: Float) {
    val c = Color.White.copy(alpha = alpha)
    val r = width * 0.22f
    drawCircle(c, r, Offset(cx - width * 0.22f, cy))
    drawCircle(c, r * 1.35f, Offset(cx, cy - r * 0.35f))
    drawCircle(c, r * 1.05f, Offset(cx + width * 0.24f, cy))
    drawRect(c, Offset(cx - width * 0.22f, cy), Size(width * 0.46f, r))
}

/** Bukit bergelombang memenuhi lebar, dari garis `y` ke bawah. */
private fun hills(w: Float, y: Float, amp: Float, phase: Float, freq: Float): Path {
    val p = Path()
    p.moveTo(0f, y)
    val steps = 24
    for (i in 0..steps) {
        val x = w * i / steps
        val yy = y - amp * (0.5f + 0.5f * kotlin.math.sin(phase + freq * 2f * Math.PI.toFloat() * i / steps))
        p.lineTo(x, yy)
    }
    p.lineTo(w, 10_000f)
    p.lineTo(0f, 10_000f)
    p.close()
    return p
}

private fun DrawScope.treeCluster(cx: Float, baseY: Float, width: Float, h: Float) {
    val r = width * 0.30f
    drawCircle(TreeDark, r * 1.25f, Offset(cx, baseY - r * 0.55f))
    drawCircle(TreeLight, r, Offset(cx - r * 1.05f, baseY - r * 0.25f))
    drawCircle(TreeLight, r * 0.9f, Offset(cx + r * 1.05f, baseY - r * 0.3f))
    drawCircle(TreeDark, r * 0.85f, Offset(cx + r * 0.15f, baseY - r * 1.55f))
}

private fun DrawScope.torii(cx: Float, topY: Float, baseY: Float, scale: Float) {
    val pillarW = scale * 0.012f
    val half = scale * 0.046f
    // Tiang.
    drawRect(ToriiRed, Offset(cx - half - pillarW / 2, topY + (baseY - topY) * 0.10f), Size(pillarW, (baseY - topY) * 0.90f))
    drawRect(ToriiRed, Offset(cx + half - pillarW / 2, topY + (baseY - topY) * 0.10f), Size(pillarW, (baseY - topY) * 0.90f))
    // Balok kedua (nuki).
    drawRect(ToriiRed, Offset(cx - half - pillarW * 1.6f, topY + (baseY - topY) * 0.30f), Size(half * 2 + pillarW * 3.2f, pillarW * 0.8f))
    // Papan nama kecil.
    drawRect(ToriiDark, Offset(cx - pillarW * 0.9f, topY + (baseY - topY) * 0.14f), Size(pillarW * 1.8f, (baseY - topY) * 0.15f))
    // Balok atas (shimaki + kasagi) melengkung ke atas di ujungnya.
    val lw = scale * 0.092f
    val thick = pillarW * 1.3f
    val beam = Path().apply {
        moveTo(cx - lw, topY - thick * 0.9f)
        quad(Offset(cx - lw, topY - thick * 0.9f), Offset(cx, topY + thick * 1.6f), Offset(cx + lw, topY - thick * 0.9f))
        lineTo(cx + lw * 0.93f, topY + thick * 0.35f)
        quad(Offset(cx + lw * 0.93f, topY + thick * 0.35f), Offset(cx, topY + thick * 2.5f), Offset(cx - lw * 0.93f, topY + thick * 0.35f))
        close()
    }
    drawPath(beam, ToriiDark)
    drawRect(ToriiRed, Offset(cx - half - pillarW * 1.1f, topY + thick * 1.05f), Size(half * 2 + pillarW * 2.2f, pillarW * 0.9f))
}

private fun DrawScope.pagoda(cx: Float, baseY: Float, unit: Float) {
    // Tiga tingkat; makin ke atas makin kecil.
    var y = baseY
    for (i in 0 until 3) {
        val bodyW = unit * (1.55f - 0.30f * i)
        val bodyH = unit * 0.62f
        val roofW = bodyW * 1.55f
        val roofH = unit * 0.34f
        drawRect(PagodaBody, Offset(cx - bodyW / 2, y - bodyH), Size(bodyW, bodyH))
        drawRect(PagodaRoof.copy(alpha = 0.55f), Offset(cx - bodyW * 0.11f, y - bodyH * 0.78f), Size(bodyW * 0.22f, bodyH * 0.55f))
        val roof = Path().apply {
            moveTo(cx - roofW / 2, y - bodyH)
            lineTo(cx - bodyW * 0.30f, y - bodyH - roofH)
            lineTo(cx + bodyW * 0.30f, y - bodyH - roofH)
            lineTo(cx + roofW / 2, y - bodyH)
            quad(Offset(cx + roofW / 2, y - bodyH), Offset(cx, y - bodyH + roofH * 0.30f), Offset(cx - roofW / 2, y - bodyH))
            close()
        }
        drawPath(roof, PagodaRoof)
        y -= bodyH + roofH * 0.80f
    }
    // Puncak.
    drawRect(PagodaRoof, Offset(cx - unit * 0.025f, y - unit * 0.55f), Size(unit * 0.05f, unit * 0.60f))
    drawCircle(PagodaRoof, unit * 0.07f, Offset(cx, y - unit * 0.30f))
    drawCircle(PagodaRoof, unit * 0.05f, Offset(cx, y - unit * 0.48f))
}
