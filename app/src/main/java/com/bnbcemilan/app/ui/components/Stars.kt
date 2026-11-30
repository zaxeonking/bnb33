package com.bnbcemilan.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors

/** Satu bintang rating (ikon vektor, bukan karakter). Penuh = oranye, kosong = garis abu. */
@Composable
fun StarIcon(
    filled: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    filledColor: Color = BnbColors.Orange,
    emptyColor: Color = BnbColors.Muted.copy(alpha = 0.6f),
) {
    Icon(
        imageVector = if (filled) BnbIcons.StarFilled else BnbIcons.Star,
        contentDescription = null,
        tint = if (filled) filledColor else emptyColor,
        modifier = modifier.size(size),
    )
}

/** Lima bintang berurutan; [filled] bintang pertama terisi. Pemanggil yang memasang deskripsi aksesibilitas. */
@Composable
fun StarRow(filled: Int, size: Dp, modifier: Modifier = Modifier, gap: Dp = 2.dp) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..5) StarIcon(filled = i <= filled, size = size)
    }
}
