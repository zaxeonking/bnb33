package com.bnbcemilan.app.ui.cart

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.domain.Kelas
import com.bnbcemilan.app.ui.theme.BnbColors

/**
 * Keyboard kelas buatan sendiri (port `.kbd` di web). Bukan TextField, jadi keyboard sistem tidak muncul.
 * Tombol yang tidak mungkin membentuk kelas resmi dinonaktifkan oleh mesin [Kelas].
 */
@Composable
fun KelasKeypad(
    current: String,
    onKey: (String) -> Unit,
    onDelete: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(BnbColors.White)
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.widthIn(max = 420.dp).fillMaxWidth().semantics { contentDescription = "Keyboard kelas" },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Kelas.KEYS.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key ->
                        KeypadKey(
                            label = key,
                            enabled = Kelas.isKeyEnabled(current, key),
                            onClick = { onKey(key) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KeypadKey(
                    label = "\u232B",
                    enabled = Kelas.isDeleteEnabled(current),
                    onClick = onDelete,
                    modifier = Modifier.weight(2f),
                    textColor = BnbColors.Brown,
                    description = "Hapus",
                )
                KeypadKey(
                    label = "Selesai",
                    enabled = true,
                    onClick = onDone,
                    modifier = Modifier.weight(2f),
                    fill = BnbColors.Olive,
                    textColor = BnbColors.White,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun KeypadKey(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fill: Color = BnbColors.Cream,
    textColor: Color = BnbColors.Dark,
    fontSize: androidx.compose.ui.unit.TextUnit = 18.sp,
    description: String? = null,
) {
    val shape = RoundedCornerShape(12.dp)
    val borderColor = if (fill == BnbColors.Cream) BnbColors.Line else fill
    Box(
        modifier = modifier
            .height(48.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .background(fill, shape)
            .border(1.5.dp, borderColor, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = textColor, fontWeight = FontWeight.Bold, fontSize = fontSize)
    }
}
