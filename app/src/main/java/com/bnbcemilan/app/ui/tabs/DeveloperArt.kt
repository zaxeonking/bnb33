package com.bnbcemilan.app.ui.tabs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate

/**
 * Ilustrasi pemandangan Jepang (Gunung Fuji, gerbang torii, pagoda, awan, bukit, kelopak sakura) yang
 * digambar dengan Canvas: vektor murni, tanpa aset gambar / dependency baru, digambar sekali (statis)
 * sehingga ringan di HP kelas menengah. Dipakai di header dan footer halaman Tim Pengembang.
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

/** Header: langit, awan, Fuji, torii, bukit & pepohonan. Tinggi bebas; elemen utama di sisi kanan, teks di kiri. */
@Composable
fun DeveloperHeaderArt(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Langit.
        drawRect(Brush.verticalGradient(listOf(SkyTop, SkyMid, DevPalette.Background), startY = 0f, endY = h))

        // Awan.
        cloud(w * 0.20f, h * 0.20f, w * 0.20f, 0.95f)
        cloud(w * 0.52f, h * 0.10f, w * 0.12f, 0.8f)
        cloud(w * 0.93f, h * 0.15f, w * 0.17f, 0.9f)

        // Gunung Fuji: lereng melengkung, puncak datar kecil, tudung salju bergerigi.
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

        // Tabir putih lembut di kiri supaya judul tetap terbaca di atas ilustrasi.
        drawRect(
            Brush.horizontalGradient(
                listOf(Color.White.copy(alpha = 0.72f), Color.White.copy(alpha = 0.40f), Color.Transparent),
                startX = 0f, endX = w * 0.78f,
            ),
            size = Size(w, h),
        )

        // Bukit jauh + torii di atasnya.
        drawPath(hills(w, h * 0.80f, h * 0.05f, 0.0f, 1.6f), HillFar)
        torii(cx = w * 0.875f, topY = h * 0.57f, baseY = h * 0.84f, scale = w)

        // Bukit tengah dan pepohonan di sudut.
        drawPath(hills(w, h * 0.88f, h * 0.05f, 1.3f, 1.1f), HillMid)
        treeCluster(w * 0.06f, h * 0.93f, w * 0.20f, h)
        treeCluster(w * 0.98f, h * 0.95f, w * 0.17f, h)

        petals(
            w, h,
            listOf(
                Triple(0.07f, 0.30f, 30f), Triple(0.30f, 0.50f, -20f), Triple(0.62f, 0.18f, 50f),
                Triple(0.93f, 0.42f, 10f), Triple(0.48f, 0.72f, -40f), Triple(0.16f, 0.64f, 25f),
            ),
        )

    }
}

/** Footer: bukit berlapis, pagoda di kiri, pepohonan, kelopak sakura. Bagian atas transparan agar menyatu dengan latar. */
@Composable
fun DeveloperFooterArt(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawPath(hills(w, h * 0.50f, h * 0.10f, 0.5f, 1.3f), HillFar.copy(alpha = 0.55f))
        drawPath(hills(w, h * 0.70f, h * 0.08f, 2.0f, 1.0f), HillMid)
        pagoda(cx = w * 0.15f, baseY = h * 0.80f, unit = h * 0.16f)
        treeCluster(w * 0.02f, h * 1.02f, w * 0.22f, h)
        treeCluster(w * 0.97f, h * 1.02f, w * 0.20f, h)
        treeCluster(w * 0.42f, h * 1.06f, w * 0.14f, h)
        petals(
            w, h,
            listOf(
                Triple(0.08f, 0.28f, 20f), Triple(0.30f, 0.55f, -30f), Triple(0.72f, 0.30f, 40f),
                Triple(0.90f, 0.55f, 0f), Triple(0.55f, 0.20f, -15f),
            ),
        )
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

private fun DrawScope.petals(w: Float, h: Float, spots: List<Triple<Float, Float, Float>>) {
    val pw = w * 0.022f
    for ((fx, fy, deg) in spots) {
        val c = Offset(w * fx, h * fy)
        rotate(deg, c) {
            drawOval(Petal.copy(alpha = 0.85f), Offset(c.x - pw, c.y - pw * 0.55f), Size(pw * 2f, pw * 1.1f))
        }
    }
}
