package com.bnbcemilan.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.bnbcemilan.app.R

// Gaya huruf ala Gojek (geometris, bersih, tebal untuk judul). Gojek Sans milik Gojek dan tidak bisa
// dibundel, jadi dipakai DM Sans (lisensi OFL) yang bentuknya paling dekat. Bobot dibuat statis agar jalan di minSdk 23.
val BnbFontFamily = FontFamily(
    Font(R.font.dmsans_regular, FontWeight.Normal),
    Font(R.font.dmsans_medium, FontWeight.Medium),
    Font(R.font.dmsans_semibold, FontWeight.SemiBold),
    Font(R.font.dmsans_bold, FontWeight.Bold),
    Font(R.font.dmsans_extrabold, FontWeight.ExtraBold)
)

private fun TextStyle.bnb(weight: FontWeight? = null) =
    copy(fontFamily = BnbFontFamily, fontWeight = weight ?: fontWeight)

private val Base = Typography()

val BnbTypography = Typography(
    displayLarge = Base.displayLarge.bnb(FontWeight.ExtraBold),
    displayMedium = Base.displayMedium.bnb(FontWeight.ExtraBold),
    displaySmall = Base.displaySmall.bnb(FontWeight.ExtraBold),
    headlineLarge = Base.headlineLarge.bnb(FontWeight.Bold),
    headlineMedium = Base.headlineMedium.bnb(FontWeight.Bold),
    headlineSmall = Base.headlineSmall.bnb(FontWeight.Bold),
    titleLarge = Base.titleLarge.bnb(FontWeight.Bold),
    titleMedium = Base.titleMedium.bnb(FontWeight.SemiBold),
    titleSmall = Base.titleSmall.bnb(FontWeight.SemiBold),
    bodyLarge = Base.bodyLarge.bnb(),
    bodyMedium = Base.bodyMedium.bnb(),
    bodySmall = Base.bodySmall.bnb(),
    labelLarge = Base.labelLarge.bnb(FontWeight.SemiBold),
    labelMedium = Base.labelMedium.bnb(FontWeight.Medium),
    labelSmall = Base.labelSmall.bnb(FontWeight.Medium)
)
