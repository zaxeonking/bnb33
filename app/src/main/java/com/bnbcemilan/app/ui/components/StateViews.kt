package com.bnbcemilan.app.ui.components

import com.bnbcemilan.app.ui.icons.BnbIcons
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.alpha
import com.bnbcemilan.app.ui.theme.BnbColors

/** Tombol utama (oranye, tinggi min 48dp). [enabled] = false -> redup & tak bisa diketuk. */
@Composable
fun BnbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: androidx.compose.ui.graphics.Color = BnbColors.Orange,
    trailingIcon: ImageVector? = null,
) {
    Box(
        modifier = modifier
            .pressScale(0.97f)
            .defaultMinSize(minHeight = 48.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .background(color, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text, color = BnbColors.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center)
            if (trailingIcon != null) {
                Icon(trailingIcon, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Keadaan memuat. */
@Composable
fun LoadingState(message: String = "Memuat…", modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CircularProgressIndicator(color = BnbColors.Olive, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
        Text(message, color = BnbColors.Muted, fontSize = 14.sp)
    }
}

/** Keadaan gagal/offline yang seragam di semua layar: pesan siap tampil + tombol "Coba lagi". */
@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier, retrying: Boolean = false) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(BnbIcons.Offline, contentDescription = null, tint = BnbColors.Brown.copy(alpha = 0.7f), modifier = Modifier.size(44.dp))
        Text("Belum bisa terhubung", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = BnbColors.OliveDeep, textAlign = TextAlign.Center)
        Text(message, color = BnbColors.Muted, fontSize = 14.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        BnbButton(
            text = if (retrying) "Memuat…" else "Coba lagi",
            onClick = onRetry,
            enabled = !retrying,
            color = BnbColors.Olive,
        )
    }
}
