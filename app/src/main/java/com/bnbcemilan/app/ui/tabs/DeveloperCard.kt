package com.bnbcemilan.app.ui.tabs

import android.os.Build
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.annotation.DrawableRes
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.BuildConfig
import com.bnbcemilan.app.R
import com.bnbcemilan.app.core.StoreConfig
import com.bnbcemilan.app.ui.components.FitText
import com.bnbcemilan.app.ui.components.Links
import com.bnbcemilan.app.ui.components.pressScale
import com.bnbcemilan.app.ui.components.rememberLenisFling
import com.bnbcemilan.app.ui.components.rememberReducedMotion
import com.bnbcemilan.app.ui.components.staggerIn
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.icons.BnbIcons

/** Label versi di Profil: "v" + versionName dari app/build.gradle.kts; build = versionCode dari CI, jadi laporan bug bisa dicocokkan ke APK-nya. */
private val APP_VERSION = "v${BuildConfig.VERSION_NAME}"

private data class Dev(val name: String, val kelas: String, val color: Color, @DrawableRes val photo: Int)

private val Anra = Dev("Anra", "X-E4", DevPalette.Olive, R.drawable.dev_anra)
private val Aziz = Dev("Aziz", "X-E7", DevPalette.Accent, R.drawable.dev_aziz)

private val CardSoft = Color(0xFFF3F2EC)
private val Hairline = Color(0xFFE6E2D6)

/**
 * Halaman penuh "Tim Pengembang" (dibuka dari tombol keempat di tab Profil, lewat InfoPageScreen):
 * header ilustrasi bertema alam Jepang, peran tiap orang, tombol lapor bug (WhatsApp admin),
 * ucapan terima kasih, versi aplikasi, dan hak cipta. Halaman ini menggambar sendiri area di bawah
 * status bar (AppRoot tidak menambah padding status bar untuk halaman ini).
 */
@Composable
fun DeveloperPage(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val reduced = rememberReducedMotion()
    // Fade-in ringan saat halaman dibuka.
    val fade = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { if (!reduced) fade.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Posisi gulir dipakai ilustrasi header/footer untuk efek paralaks (dibaca di graphicsLayer, bukan recomposition).
    val scrollState = rememberScrollState()

    Column(
        modifier
            .fillMaxWidth()
            .background(DevPalette.Background)
            .verticalScroll(scrollState, flingBehavior = rememberLenisFling())
            .graphicsLayer { alpha = fade.value },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DeveloperHeader(onBack, scroll = { scrollState.value })

        // Kartu utama naik menimpa bagian bawah header (seperti desain).
        Column(Modifier.pullUp(28.dp).wrapWidth(520.dp)) {
            MainCard()
            Spacer(Modifier.height(16.dp))
            ThankYouCard()
        }

        DeveloperFooter(navBottom, fromBottom = { scrollState.maxValue - scrollState.value })
    }
}

/** Mengurangi tinggi yang dilaporkan ke atas lalu menggeser konten naik: menimpa elemen di atasnya tanpa celah di bawah. */
private fun Modifier.pullUp(amount: Dp): Modifier = this.layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    val up = amount.roundToPx()
    layout(p.width, (p.height - up).coerceAtLeast(0)) { p.place(0, -up) }
}

// ---------------------------------------------------------------------------------------------
// Header
// ---------------------------------------------------------------------------------------------

@Composable
private fun DeveloperHeader(onBack: () -> Unit, scroll: () -> Int) {
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val reduced = rememberReducedMotion()
    val fadePx = with(LocalDensity.current) { 180.dp.toPx() }
    Box(Modifier.fillMaxWidth().height(statusTop + 236.dp)) {
        DeveloperHeaderArt(Modifier.matchParentSize(), scroll = scroll)

        // Tombol kembali: fungsi sama dengan sebelumnya (onBack dari AppRoot).
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = statusTop + 12.dp)
                .size(48.dp)
                .pressScale(0.94f)
                .shadow(6.dp, RoundedCornerShape(16.dp), ambientColor = DevPalette.Olive.copy(alpha = 0.25f), spotColor = DevPalette.Olive.copy(alpha = 0.25f))
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.92f))
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = "Kembali" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(BnbIcons.Back, contentDescription = null, tint = DevPalette.Olive, modifier = Modifier.size(24.dp))
        }

        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, end = 120.dp, bottom = 80.dp)
                // Judul tertinggal di belakang isi lalu memudar saat halaman digulir (paralaks).
                .graphicsLayer {
                    if (!reduced) {
                        val s = scroll().toFloat()
                        translationY = s * 0.35f
                        alpha = (1f - s / fadePx).coerceIn(0f, 1f)
                    }
                },
        ) {
            FitText(
                "Tim Pengembang",
                fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = DevPalette.Text,
                modifier = Modifier.semantics { heading() },
                minSize = 20.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Orang-orang di balik ${StoreConfig.NAME}",
                fontSize = 14.sp, lineHeight = 19.sp, color = DevPalette.TextMuted,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Kartu utama: pengembang + tombol lapor bug
// ---------------------------------------------------------------------------------------------

@Composable
private fun MainCard() {
    val context = LocalContext.current
    val versionText = "$APP_VERSION (build ${BuildConfig.VERSION_CODE})"
    val shape = RoundedCornerShape(28.dp)

    Column(
        Modifier
            .fillMaxWidth()
            .shadow(8.dp, shape, clip = false, ambientColor = DevPalette.Olive.copy(alpha = 0.18f), spotColor = DevPalette.Olive.copy(alpha = 0.22f))
            .background(DevPalette.Surface, shape)
            .border(1.dp, Hairline.copy(alpha = 0.7f), shape)
            .padding(horizontal = 16.dp, vertical = 18.dp),
    ) {
        SectionTitle(icon = BnbIcons.People, title = "Dibuat oleh", iconBackground = null)
        Spacer(Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DevCard(index = 1, role = "Website", roleIcon = BnbIcons.Code, badgeIcon = BnbIcons.Globe, devs = listOf(Anra))
            DevCard(index = 2, role = "Aplikasi Android", roleIcon = BnbIcons.Android, badgeIcon = BnbIcons.Android, devs = listOf(Aziz))
            DevCard(index = 3, role = "Desain", roleIcon = BnbIcons.Palette, badgeIcon = BnbIcons.Palette, devs = listOf(Anra, Aziz))
        }

        Spacer(Modifier.height(16.dp))
        BugReportButton(
            onClick = {
                val text = android.net.Uri.encode(
                    "Halo Admin BnB Cemilan, saya mau lapor bug / kasih masukan.\n\n" +
                        "Masalah: \n\n" +
                        "Versi app: $versionText\n" +
                        "HP: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})",
                )
                if (!Links.open(context, "https://wa.me/${StoreConfig.WHATSAPP_NUMBER}?text=$text")) {
                    Toast.makeText(context, "Tidak ada aplikasi yang bisa membuka tautan ini.", Toast.LENGTH_SHORT).show()
                }
            },
        )
    }
}

/** Judul section: ikon + judul + garis tipis yang mengisi sisa lebar. */
@Composable
private fun SectionTitle(icon: ImageVector, title: String, iconBackground: Color?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (iconBackground != null) {
            Box(Modifier.size(30.dp).background(iconBackground, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        } else {
            Icon(icon, contentDescription = null, tint = DevPalette.Olive, modifier = Modifier.size(28.dp))
        }
        Text(
            title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = DevPalette.Text,
            modifier = Modifier.semantics { heading() },
        )
        Box(Modifier.weight(1f).height(1.dp).background(DevPalette.Olive.copy(alpha = 0.45f)))
    }
}

/** Satu kartu pengembang: foto bulat besar (bertumpuk bila lebih dari satu) dengan lencana ikon peran di bawahnya, peran, nama, kelas. */
@Composable
private fun DevCard(index: Int, role: String, roleIcon: ImageVector, badgeIcon: ImageVector, devs: List<Dev>) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .staggerIn(index)
            .fillMaxWidth()
            .pressScale(0.98f)
            .background(CardSoft, shape)
            .border(1.dp, Hairline.copy(alpha = 0.6f), shape)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Foto besar; lencana peran (web / Android / desain) di BAWAH foto, menimpa tepi bawahnya di tengah.
        val avatar = 72.dp
        val overlap = 24.dp
        val badge = 32.dp
        val groupWidth = avatar + (avatar - overlap) * (devs.size - 1)
        Box(Modifier.width(groupWidth).height(avatar + badge / 2)) {
            devs.forEachIndexed { i, dev ->
                Image(
                    painter = painterResource(dev.photo),
                    contentDescription = "Foto ${dev.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .offset(x = (avatar - overlap) * i)
                        .size(avatar)
                        .clip(CircleShape)
                        .background(dev.color, CircleShape)
                        .border(2.5.dp, DevPalette.Surface, CircleShape),
                )
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .size(badge)
                    .shadow(3.dp, CircleShape)
                    .background(DevPalette.Surface, CircleShape)
                    .border(1.dp, Hairline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(badgeIcon, contentDescription = null, tint = DevPalette.Olive, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(roleIcon, contentDescription = null, tint = DevPalette.Olive, modifier = Modifier.size(14.dp))
                Text(role, fontSize = 12.sp, color = DevPalette.TextMuted, fontWeight = FontWeight.Medium, maxLines = 1)
            }
            FitText(
                devs.joinToString(" & ") { it.name },
                fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = DevPalette.Text,
            )
            Text(devs.joinToString(" · ") { it.kelas }, fontSize = 13.sp, color = DevPalette.TextMuted)
        }
        // Hiasan kecil (bukan tombol).
        Icon(
            BnbIcons.Sparkle, contentDescription = null,
            tint = DevPalette.SoftGreen.copy(alpha = 0.75f),
            modifier = Modifier.padding(start = 8.dp, end = 4.dp).size(18.dp),
        )
    }
}

/** Tombol utama hijau zaitun dengan ikon bug, panah di kanan, dan ripple saat ditekan. */
@Composable
private fun BugReportButton(onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .pressScale(0.97f)
            .shadow(6.dp, shape, ambientColor = DevPalette.Olive.copy(alpha = 0.30f), spotColor = DevPalette.Olive.copy(alpha = 0.40f))
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xFF55702A), DevPalette.Olive, Color(0xFF72904A))))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(BnbIcons.Bug, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        Box(Modifier.weight(1f)) {
            FitText("Lapor Bug / Kasih Masukan", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Icon(BnbIcons.Chevron, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Terima kasih
// ---------------------------------------------------------------------------------------------

@Composable
private fun ThankYouCard() {
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .shadow(5.dp, shape, clip = false, ambientColor = DevPalette.Olive.copy(alpha = 0.14f), spotColor = DevPalette.Olive.copy(alpha = 0.16f))
            .background(DevPalette.Surface, shape)
            .border(1.dp, Hairline.copy(alpha = 0.7f), shape),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 18.dp)) {
            // Baris judul menyisakan ruang di kanan untuk maskot, supaya ilustrasi tidak menutupi teks.
            Row(Modifier.padding(end = 72.dp)) {
                SectionTitle(icon = BnbIcons.Info, title = "Terima Kasih", iconBackground = DevPalette.Olive)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Untuk bapak/ibu guru yang membimbing, pemilik BnB Cemilan yang sudah percaya, " +
                    "dan teman-teman tester yang rela mencoba versi yang masih banyak bug-nya.",
                fontSize = 14.sp, lineHeight = 21.sp, color = DevPalette.Text.copy(alpha = 0.82f),
            )
        }
        // Maskot chibi (logo aplikasi) sebagai dekorasi di sudut kanan atas, di luar area teks.
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-12).dp, y = (-14).dp)
                .size(60.dp)
                .shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = DevPalette.Olive.copy(alpha = 0.2f), spotColor = DevPalette.Olive.copy(alpha = 0.2f))
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Footer
// ---------------------------------------------------------------------------------------------

@Composable
private fun DeveloperFooter(navBottom: Dp, fromBottom: () -> Int) {
    Box(Modifier.fillMaxWidth().height(190.dp + navBottom)) {
        DeveloperFooterArt(Modifier.matchParentSize(), fromBottom = fromBottom)
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBottom + 26.dp)
                .background(Color(0xFFE4ECD8).copy(alpha = 0.92f), RoundedCornerShape(24.dp))
                .padding(horizontal = 34.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Versi $APP_VERSION (build ${BuildConfig.VERSION_CODE})",
                fontSize = 14.sp, color = DevPalette.Text, textAlign = TextAlign.Center,
            )
            Text(
                "© 2026 ${StoreConfig.NAME}",
                fontSize = 14.sp, color = DevPalette.Text, textAlign = TextAlign.Center,
            )
        }
    }
}
