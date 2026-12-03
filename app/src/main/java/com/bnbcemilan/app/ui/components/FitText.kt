package com.bnbcemilan.app.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Teks satu baris yang MENGECIL sendiri (x0,92 tiap langkah, sampai [minSize]) bila tidak muat di lebarnya,
 * supaya tidak terpotong di HP yang lebarnya sempit. Selama mengecil dipakai overflow Clip (dengan Ellipsis,
 * didOverflowWidth tidak terdeteksi), dan teks baru digambar setelah ukurannya pas supaya tidak berkedip.
 * Bila di ukuran terkecil masih tak muat, dipotong dengan "...".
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
    var ready by remember(text, fontSize) { mutableStateOf(false) }
    Text(
        text,
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        color = color,
        fontSize = size.sp,
        fontWeight = fontWeight,
        textDecoration = textDecoration,
        maxLines = 1,
        softWrap = false,
        overflow = if (size <= minSize.value) TextOverflow.Ellipsis else TextOverflow.Clip,
        onTextLayout = { r ->
            if (r.didOverflowWidth && size > minSize.value) size = (size * 0.92f).coerceAtLeast(minSize.value)
            else ready = true
        },
    )
}
