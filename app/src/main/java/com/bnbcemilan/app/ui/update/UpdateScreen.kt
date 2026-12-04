package com.bnbcemilan.app.ui.update

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.BuildConfig
import com.bnbcemilan.app.data.update.AppUpdate
import com.bnbcemilan.app.ui.components.pressScale
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors

/**
 * Halaman penuh "Perbarui versi" yang muncul saat ada APK yang lebih baru: tombol kembali + judul di atas,
 * ilustrasi, ajakan update, lalu "Update sekarang" (buka unduhan APK) dan "Nanti aja" (tutup; muncul lagi
 * saat aplikasi dibuka berikutnya). Tombol kembali / Back sistem sama dengan "Nanti aja".
 */
@Composable
fun UpdateScreen(
    update: AppUpdate,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(BnbColors.Cream)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Bilah atas: panah kembali + judul rata kiri.
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button, onClick = onLater)
                    .semantics { contentDescription = "Kembali" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(BnbIcons.Back, contentDescription = null, tint = BnbColors.Dark, modifier = Modifier.size(26.dp))
            }
            Text(
                "Perbarui versi",
                fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.Dark,
                modifier = Modifier.padding(start = 6.dp).semantics { heading() },
            )
        }

        // Isi: ilustrasi + teks, di tengah dan bisa digulir di layar yang pendek / teks besar.
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            UpdateArt(
                Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .aspectRatio(1.12f),
            )
            Spacer(Modifier.height(28.dp))
            Text(
                "Update BnB Cemilan, yuk!",
                fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.Dark,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Versi baru sudah tersedia. Yuk, update ke versi terbaru biar makin lancar dan bug-nya makin sedikit.",
                fontSize = 16.sp, lineHeight = 24.sp, color = BnbColors.Muted, textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Versi kamu: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})  →  " +
                    "terbaru: v${update.versionName} (build ${update.versionCode})",
                fontSize = 12.5.sp, lineHeight = 18.sp, color = BnbColors.Muted.copy(alpha = 0.85f), textAlign = TextAlign.Center,
            )
        }

        // Tombol di bawah.
        Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val pill = RoundedCornerShape(32.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .pressScale(0.98f)
                    .clip(pill)
                    .background(BnbColors.Olive)
                    .clickable(role = Role.Button, onClick = onUpdate),
                contentAlignment = Alignment.Center,
            ) {
                Text("Update sekarang", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .pressScale(0.98f)
                    .clip(pill)
                    .border(2.dp, BnbColors.Olive, pill)
                    .clickable(role = Role.Button, onClick = onLater),
                contentAlignment = Alignment.Center,
            ) {
                Text("Nanti aja", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = BnbColors.Olive)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Ilustrasi (gambar sendiri dengan Canvas): toko camilan + ponsel dengan panah update, kue, kilau.
// ---------------------------------------------------------------------------------------------

private val Sunny = Color(0xFFF2A32C)
private val SunnyLine = Color(0xFFEE7F0E)
private val Phone = Color(0xFFFFFFFF)
private val PhoneEdge = Color(0xFF2F3B1A)
private val Cookie = Color(0xFFC07B3F)
private val CookieChip = Color(0xFF6B3F1D)
private val Leaf = Color(0xFF7E9B4A)

@Composable
private fun UpdateArt(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height

        // Latar oranye bersudut membulat.
        val bx = w * 0.04f; val bTop = h * 0.24f; val bw = w * 0.92f; val bh = h * 0.68f
        drawRoundRect(Sunny, Offset(bx, bTop), Size(bw, bh), CornerRadius(w * 0.09f))

        // Garis bangunan toko (kiri dan kanan) + garis tanah.
        val line = Stroke(width = w * 0.006f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val ground = bTop + bh * 0.82f
        drawLine(SunnyLine, Offset(bx, ground), Offset(bx + bw, ground), strokeWidth = w * 0.006f)
        // Bangunan kiri.
        drawRect(SunnyLine, Offset(bx + bw * 0.02f, bTop + bh * 0.42f), Size(bw * 0.22f, ground - (bTop + bh * 0.42f)), style = line)
        window(bx + bw * 0.06f, bTop + bh * 0.50f, bw * 0.12f, bh * 0.14f, line)
        window(bx + bw * 0.06f, bTop + bh * 0.72f - bh * 0.03f, bw * 0.12f, bh * 0.14f, line)
        // Bangunan kanan dengan kanopi bergerigi.
        val rx = bx + bw * 0.78f
        drawRect(SunnyLine, Offset(rx, bTop + bh * 0.40f), Size(bw * 0.20f, ground - (bTop + bh * 0.40f)), style = line)
        window(rx + bw * 0.04f, bTop + bh * 0.48f, bw * 0.12f, bh * 0.14f, line)
        val awningY = bTop + bh * 0.70f
        for (i in 0 until 4) {
            drawArc(
                SunnyLine, startAngle = 0f, sweepAngle = 180f, useCenter = false,
                topLeft = Offset(rx + bw * (0.02f + 0.045f * i), awningY),
                size = Size(bw * 0.045f, bh * 0.06f), style = line,
            )
        }
        // Bangunan tengah-kanan (di belakang ponsel).
        drawRect(SunnyLine, Offset(bx + bw * 0.62f, bTop + bh * 0.58f), Size(bw * 0.14f, ground - (bTop + bh * 0.58f)), style = line)

        // Daun di kiri-kanan ponsel.
        leaf(w * 0.27f, h * 0.55f, w * 0.10f, -35f)
        leaf(w * 0.73f, h * 0.50f, w * 0.09f, 40f)

        // Ponsel: badan putih, layar hijau zaitun, panah update dalam lingkaran, baris teks dan bar kemajuan.
        val pw = w * 0.30f; val ph = h * 0.74f
        val px = (w - pw) / 2f; val py = h * 0.07f
        drawRoundRect(PhoneEdge.copy(alpha = 0.16f), Offset(px + w * 0.012f, py + h * 0.018f), Size(pw, ph), CornerRadius(w * 0.055f))
        drawRoundRect(Phone, Offset(px, py), Size(pw, ph), CornerRadius(w * 0.055f))
        val inset = w * 0.016f
        val sx = px + inset; val sy = py + inset * 1.6f; val sw = pw - inset * 2; val sh = ph - inset * 3.2f
        drawRoundRect(
            Brush.verticalGradient(listOf(Color(0xFF6C8A3C), BnbColors.Olive), startY = sy, endY = sy + sh),
            Offset(sx, sy), Size(sw, sh), CornerRadius(w * 0.042f),
        )
        // Lubang kamera.
        drawCircle(PhoneEdge.copy(alpha = 0.5f), w * 0.007f, Offset(px + pw / 2f, sy + sh * 0.035f))
        // Lingkaran + panah ke atas.
        val ccx = px + pw / 2f; val ccy = sy + sh * 0.36f; val cr = pw * 0.26f
        drawCircle(Color.White, cr, Offset(ccx, ccy))
        val arrow = Stroke(width = cr * 0.20f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val shaft = Path().apply { moveTo(ccx, ccy + cr * 0.42f); lineTo(ccx, ccy - cr * 0.42f) }
        val head = Path().apply {
            moveTo(ccx - cr * 0.38f, ccy - cr * 0.05f); lineTo(ccx, ccy - cr * 0.45f); lineTo(ccx + cr * 0.38f, ccy - cr * 0.05f)
        }
        drawPath(shaft, BnbColors.Olive, style = arrow)
        drawPath(head, BnbColors.Olive, style = arrow)
        // Baris teks (rangka) + bar kemajuan.
        val barH = sh * 0.025f
        drawRoundRect(Color.White.copy(alpha = 0.55f), Offset(sx + sw * 0.18f, sy + sh * 0.64f), Size(sw * 0.64f, barH), CornerRadius(barH))
        drawRoundRect(Color.White.copy(alpha = 0.35f), Offset(sx + sw * 0.28f, sy + sh * 0.70f), Size(sw * 0.44f, barH), CornerRadius(barH))
        val trackY = sy + sh * 0.82f
        drawRoundRect(Color.White.copy(alpha = 0.30f), Offset(sx + sw * 0.14f, trackY), Size(sw * 0.72f, barH * 1.6f), CornerRadius(barH))
        drawRoundRect(Color.White, Offset(sx + sw * 0.14f, trackY), Size(sw * 0.50f, barH * 1.6f), CornerRadius(barH))

        // Kue di kiri-bawah dan kanan-bawah.
        cookie(w * 0.19f, h * 0.80f, w * 0.085f)
        cookie(w * 0.82f, h * 0.79f, w * 0.07f)

        // Kilau.
        sparkle(w * 0.20f, h * 0.30f, w * 0.045f, Color.White)
        sparkle(w * 0.83f, h * 0.26f, w * 0.035f, Color.White)
        sparkle(w * 0.77f, h * 0.45f, w * 0.022f, Color.White.copy(alpha = 0.85f))
        sparkle(w * 0.12f, h * 0.50f, w * 0.020f, Color.White.copy(alpha = 0.85f))
    }
}

private fun DrawScope.window(x: Float, y: Float, w: Float, h: Float, style: Stroke) {
    drawRect(SunnyLine, Offset(x, y), Size(w, h), style = style)
    drawLine(SunnyLine, Offset(x + w / 2, y), Offset(x + w / 2, y + h), strokeWidth = style.width)
    drawLine(SunnyLine, Offset(x, y + h / 2), Offset(x + w, y + h / 2), strokeWidth = style.width)
}

private fun DrawScope.leaf(cx: Float, cy: Float, r: Float, deg: Float) {
    rotate(deg, Offset(cx, cy)) {
        val p = Path().apply {
            moveTo(cx, cy + r)
            cubicTo(cx - r * 0.9f, cy + r * 0.3f, cx - r * 0.7f, cy - r * 0.7f, cx, cy - r)
            cubicTo(cx + r * 0.7f, cy - r * 0.7f, cx + r * 0.9f, cy + r * 0.3f, cx, cy + r)
            close()
        }
        drawPath(p, Leaf)
        drawLine(Color.White.copy(alpha = 0.45f), Offset(cx, cy + r * 0.85f), Offset(cx, cy - r * 0.7f), strokeWidth = r * 0.07f)
    }
}

private fun DrawScope.cookie(cx: Float, cy: Float, r: Float) {
    drawCircle(Cookie, r, Offset(cx, cy))
    drawCircle(Color.White.copy(alpha = 0.18f), r * 0.82f, Offset(cx - r * 0.06f, cy - r * 0.06f))
    drawCircle(Cookie, r * 0.80f, Offset(cx, cy))
    val chips = listOf(-0.35f to -0.30f, 0.30f to -0.38f, 0.05f to 0.05f, -0.30f to 0.40f, 0.40f to 0.30f)
    for ((dx, dy) in chips) drawCircle(CookieChip, r * 0.11f, Offset(cx + dx * r, cy + dy * r))
}

/** Bintang empat sudut. */
private fun DrawScope.sparkle(cx: Float, cy: Float, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(cx, cy - r)
        cubicTo(cx, cy - r * 0.15f, cx + r * 0.15f, cy, cx + r, cy)
        cubicTo(cx + r * 0.15f, cy, cx, cy + r * 0.15f, cx, cy + r)
        cubicTo(cx, cy + r * 0.15f, cx - r * 0.15f, cy, cx - r, cy)
        cubicTo(cx - r * 0.15f, cy, cx, cy - r * 0.15f, cx, cy - r)
        close()
    }
    drawPath(p, color)
}
