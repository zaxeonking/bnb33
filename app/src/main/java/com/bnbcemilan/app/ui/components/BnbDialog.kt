package com.bnbcemilan.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bnbcemilan.app.ui.theme.BnbColors

/**
 * Dialog konfirmasi bertema BnB: kartu krem membulat, ikon bundar, judul tengah, dua tombol selebar kartu
 * (aksi utama terisi, aksi aman berbingkai) bertumpuk dengan tinggi sama. [busy] mengunci tutup + tombol.
 */
@Composable
fun BnbDialog(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = BnbColors.Orange,
    busy: Boolean = false,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !busy, dismissOnClickOutside = !busy),
    ) {
        val shape = RoundedCornerShape(28.dp)
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(BnbColors.Cream, shape)
                .border(1.dp, BnbColors.Line, shape)
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (icon != null) {
                Box(
                    Modifier.size(56.dp).background(accent.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                }
            }
            Text(
                title,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = BnbColors.OliveDeep,
                textAlign = TextAlign.Center,
            )
            content()
            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BnbButton(text = confirmText, onClick = onConfirm, enabled = !busy, color = accent, modifier = Modifier.fillMaxWidth())
                BnbOutlineButton(text = dismissText, onClick = onDismiss, enabled = !busy, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Teks isi dialog: tengah, abu hangat. */
@Composable
fun BnbDialogText(text: String, strong: Boolean = false) {
    Text(
        text,
        fontSize = if (strong) 15.sp else 14.sp,
        lineHeight = 20.sp,
        fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
        color = if (strong) BnbColors.Dark else BnbColors.Muted,
        textAlign = TextAlign.Center,
    )
}

/** Tombol sekunder: putih berbingkai olive, teks olive. Ukuran sama dengan [BnbButton]. */
@Composable
fun BnbOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .pressScale(0.97f)
            .defaultMinSize(minHeight = 48.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .background(BnbColors.White, shape)
            .border(1.5.dp, BnbColors.Olive, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = BnbColors.OliveDeep, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center)
    }
}
