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

@OptIn(ExperimentalMaterial3Api::class)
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
private const val MaxFontScale = 1.6f

/** Indikasi sentuhan yang tidak menggambar apa pun (tanpa ripple / kotak abu-abu). */
private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = NoIndicationNode()

    private class NoIndicationNode : Modifier.Node(), DrawModifierNode {
        override fun ContentDrawScope.draw() = drawContent()
    }

    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = -1
}
