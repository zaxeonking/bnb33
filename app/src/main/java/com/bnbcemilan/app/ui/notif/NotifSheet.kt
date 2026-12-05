package com.bnbcemilan.app.ui.notif

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import com.bnbcemilan.app.ui.icons.BnbIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.core.TimeText
import com.bnbcemilan.app.data.store.StoredNotif
import com.bnbcemilan.app.ui.components.BnbButton
import com.bnbcemilan.app.ui.theme.BnbColors

/**
 * Lembar notifikasi: daftar dengan waktu relatif, tandai dibaca (satu/semua), dan ketuk untuk membuka
 * tab Pesanan. [nowMs] = jam sekarang (dari AppRoot) supaya waktu relatif ikut berjalan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotifSheet(
    notifs: List<StoredNotif>,
    nowMs: Long,
    onOpen: (StoredNotif) -> Unit,
    onMarkAllRead: () -> Unit,
    onDelete: (StoredNotif) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BnbColors.Cream,
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Notifikasi", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = BnbColors.OliveDeep)
            if (notifs.isEmpty()) {
                Text(
                    "Belum ada notifikasi. Pengumuman dan status pesananmu akan muncul di sini.",
                    color = BnbColors.Muted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                )
            } else {
                LazyColumn(
                    flingBehavior = com.bnbcemilan.app.ui.components.rememberLenisFling(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    items(notifs, key = { it.id }) { n ->
                        // Geser kiri atau kanan untuk menghapus; kartu lain merapat halus.
                        SwipeNotif(n, nowMs, onOpen = { onOpen(n) }, onDelete = { onDelete(n) }, modifier = Modifier.animateItem())
                    }
                }
                Text(
                    "Geser ke kiri atau kanan untuk menghapus",
                    fontSize = 12.sp,
                    color = BnbColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                BnbButton(
                    text = "Tandai semua sudah dibaca",
                    onClick = onMarkAllRead,
                    enabled = notifs.any { !it.read },
                    color = BnbColors.Olive,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeNotif(
    n: StoredNotif,
    nowMs: Long,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    val state = rememberSwipeToDismissBoxState()
    // Sudah lewat ambang & dilepas: hapus (sekali saja).
    LaunchedEffect(state.currentValue) {
        if (state.currentValue != SwipeToDismissBoxValue.Settled) onDelete()
    }
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        backgroundContent = {
            val dir = state.dismissDirection
            // Latar merah muncul halus begitu kartu mulai digeser.
            val bg by animateColorAsState(
                if (dir != SwipeToDismissBoxValue.Settled) DeleteRed else Color.Transparent,
                tween(180),
                label = "swipeBg",
            )
            Box(
                Modifier.fillMaxSize().background(bg, shape).padding(horizontal = 22.dp),
                contentAlignment = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                if (dir != SwipeToDismissBoxValue.Settled) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(BnbIcons.Trash, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(if (n.read) BnbColors.White else Color(0xFFFFF4E0), shape)
                .border(1.5.dp, if (n.read) BnbColors.Line else BnbColors.Orange.copy(alpha = 0.5f), shape)
                .clip(shape)
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    n.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = BnbColors.Dark,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    TimeText.relative(nowMs, n.ts),
                    fontSize = 11.5.sp,
                    color = BnbColors.Muted,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Text(n.body, fontSize = 13.sp, lineHeight = 19.sp, color = BnbColors.Muted)
            Text(metaLabel(n), fontSize = 11.5.sp, color = BnbColors.Muted)
        }
    }
}

private val DeleteRed = Color(0xFFD64545)

/** Label kecil di bawah isi: pengumuman -> "Pengumuman"/"Info"; status pesanan -> nama · #ID (sama dengan web v25). */
internal fun metaLabel(n: StoredNotif): String {
    if (n.isAnnouncement) return if (n.kind == "info") "Info" else "Pengumuman"
    val id = com.bnbcemilan.app.domain.StageRules.shortId(n.orderId)
    return if (n.name.isNotBlank()) n.name + " \u00B7 " + id else id
}
