package com.bnbcemilan.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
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

@Composable
fun BnbTheme(content: @Composable () -> Unit) {
    // Semua teks (sp) diperbesar ~25% supaya mudah dibaca. Ukuran font sistem pengguna tetap ikut (dikalikan),
    // dibatasi 1,6x supaya tata letak tidak pecah.
    val base = LocalDensity.current
    val scaled = Density(base.density, (base.fontScale * TextScale).coerceAtMost(MaxFontScale))
    CompositionLocalProvider(LocalDensity provides scaled) {
        MaterialTheme(
            colorScheme = BnbLightScheme,
            typography = BnbTypography,
            content = content
        )
    }
}

/** Pengali ukuran teks seluruh aplikasi. */
const val TextScale = 1.25f
private const val MaxFontScale = 1.6f
