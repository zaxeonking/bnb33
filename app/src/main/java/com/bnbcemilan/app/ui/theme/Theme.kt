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
    // Skala universal: tampilan harus tampak sama di HP kecil/besar, dan di pengaturan "Ukuran font" /
    // "Ukuran tampilan" yang diubah pengguna. Dua langkah:
    // 1) Kepadatan (dp) dinormalkan: bila lebar layar < 360dp (HP kecil atau "Ukuran tampilan" besar),
    //    density diturunkan sampai tata letak melihat lebar 360dp. Konfigurasi ikut disesuaikan supaya
    //    kode yang membaca screenWidthDp (kolom grid, tab bar) tetap konsisten.
    // 2) Ukuran font sistem dibatasi 0,9x-1,15x, lalu dikali TextScale (1,25x) milik app.
    val base = LocalDensity.current
    val cfg = LocalConfiguration.current
    val fit = (cfg.screenWidthDp / MinLayoutWidthDp).coerceIn(MinDensityFit, 1f)
    val density = base.density * fit
    val scaled = Density(density, (base.fontScale.coerceIn(0.9f, MaxSystemFontScale) * TextScale))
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
const val TextScale = 1.25f
private const val MaxSystemFontScale = 1.15f
private const val MinLayoutWidthDp = 360f
private const val MinDensityFit = 0.8f

/** Indikasi sentuhan yang tidak menggambar apa pun (tanpa ripple / kotak abu-abu). */
private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = NoIndicationNode()

    private class NoIndicationNode : Modifier.Node(), DrawModifierNode {
        override fun ContentDrawScope.draw() = drawContent()
    }

    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = -1
}
