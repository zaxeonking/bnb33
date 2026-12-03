package com.bnbcemilan.app.ui.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import android.content.res.Configuration
import androidx.compose.ui.unit.Density

// Tema terang saja (web tidak punya mode gelap; keputusan pemilik).
private val BnbLightScheme = lightColorScheme(
    primary = BnbColors.Olive,
    onPrimary = BnbColors.White,
    secondary = BnbColors.Orange,
    onSecondary = BnbColors.White,
    tertiary = BnbColors.Brown,
    background = BnbColors.Cream,
    onBackground = BnbColors.Dark,
    surface = BnbColors.White,
    onSurface = BnbColors.Dark,
    outline = BnbColors.Line
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BnbTheme(content: @Composable () -> Unit) {
    // Skala universal: tampilan harus SAMA PERSIS (proporsinya) di HP kecil/besar, dan tidak terpengaruh
    // pengaturan "Ukuran tampilan" / "Ukuran font" sistem yang berbeda di tiap HP.
    // 1) Kepadatan (dp) dinormalkan: di HP (lebar < 600dp) density dihitung dari lebar layar sungguhan
    //    sehingga tata letak SELALU melihat lebar 360dp (bukan hanya diturunkan saat < 360dp). Hasilnya HP
    //    411dp / 384dp / 360dp / 320dp tampil dengan proporsi yang sama. Konfigurasi ikut disesuaikan supaya
    //    kode yang membaca screenWidthDp (kolom grid, tab bar) tetap konsisten.
    // 2) Ukuran font sistem diabaikan (dikunci ke FixedSystemFontScale), lalu dikali TextScale (1,125x) milik app.
    //    Teks app sudah besar; dengan ini tinggi elemen berukuran tetap (banner, kartu) tidak lagi terpotong
    //    di HP yang ukuran fontnya dibesarkan.
    // Tablet / layar lebar (>= 600dp) tidak dinormalkan: tata letaknya memakai kolom grid & lebar maksimal 1200dp.
    val base = LocalDensity.current
    val cfg = LocalConfiguration.current
    val isPhone = cfg.screenWidthDp < PhoneMaxWidthDp
    val fit = if (isPhone) {
        val widthPx = cfg.screenWidthDp * base.density
        ((widthPx / ReferenceWidthDp) / base.density).coerceIn(MinDensityFit, MaxDensityFit)
    } else 1f
    val density = base.density * fit
    val scaled = Density(density, FixedSystemFontScale * TextScale)
    val fitted = if (fit == 1f) cfg else Configuration(cfg).apply {
        screenWidthDp = (cfg.screenWidthDp / fit).toInt()
        screenHeightDp = (cfg.screenHeightDp / fit).toInt()
        smallestScreenWidthDp = (cfg.smallestScreenWidthDp / fit).toInt()
    }
    CompositionLocalProvider(LocalDensity provides scaled, LocalConfiguration provides fitted) {
        MaterialTheme(
            colorScheme = BnbLightScheme,
            typography = BnbTypography,
        ) {
            // MaterialTheme memasang ripple sebagai indikasi bawaan; ganti dengan indikasi kosong supaya
            // tidak ada kotak abu-abu pudar saat elemen ditahan/disentuh (berlaku untuk semua clickable).
            // LocalRippleConfiguration = null mematikan ripple milik komponen Material (mis. TextButton di dialog).
            CompositionLocalProvider(
                LocalIndication provides NoIndication,
                LocalRippleConfiguration provides null,
                content = content,
            )
        }
    }
}

/** Pengali ukuran teks seluruh aplikasi. */
const val TextScale = 1.125f
/** Skala font sistem yang dipakai app (1 = abaikan pengaturan "Ukuran font" HP agar tampilan seragam). */
private const val FixedSystemFontScale = 1f

/** Lebar acuan tata letak (dp) untuk semua HP. */
private const val ReferenceWidthDp = 360f

/** Layar >= ini dianggap tablet/lebar dan tidak dinormalkan. */
private const val PhoneMaxWidthDp = 600

/** Batas pengali density supaya layar yang sangat tidak lazim tidak membuat tampilan ekstrem. */
private const val MinDensityFit = 0.75f
private const val MaxDensityFit = 1.35f

/** Indikasi sentuhan yang tidak menggambar apa pun (tanpa ripple / kotak abu-abu). */
private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = NoIndicationNode()

    private class NoIndicationNode : Modifier.Node(), DrawModifierNode {
        override fun ContentDrawScope.draw() = drawContent()
    }

    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = -1
}
