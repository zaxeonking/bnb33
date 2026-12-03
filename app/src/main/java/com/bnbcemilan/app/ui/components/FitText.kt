package com.bnbcemilan.app.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Teks satu baris yang MENGECIL sendiri (per 0,5sp, sampai [minSize]) bila tidak muat di lebarnya,
 * supaya tidak terpotong di HP yang lebarnya sempit. Bila masih tak muat di ukuran terkecil, dipotong dengan "...".
 */
@Composable
fun FitText(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textDecoration: TextDecoration? = null,
    minSize: TextUnit = 11.sp,
) {
    var size by remember(text, fontSize) { mutableFloatStateOf(fontSize.value) }
    Text(
        text,
        modifier = modifier,
        color = color,
        fontSize = size.sp,
        fontWeight = fontWeight,
        textDecoration = textDecoration,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (it.didOverflowWidth && size > minSize.value) size = (size - 0.5f).coerceAtLeast(minSize.value) },
    )
}
