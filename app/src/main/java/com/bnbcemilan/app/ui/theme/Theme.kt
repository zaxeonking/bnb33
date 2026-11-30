package com.bnbcemilan.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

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
    MaterialTheme(
        colorScheme = BnbLightScheme,
        typography = BnbTypography,
        content = content
    )
}
