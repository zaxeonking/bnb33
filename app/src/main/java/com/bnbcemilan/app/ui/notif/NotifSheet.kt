package com.bnbcemilan.app.ui.notif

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
                    "Belum ada notifikasi. Status pesananmu akan muncul di sini.",
                    color = BnbColors.Muted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    items(notifs, key = { it.id }) { n ->
                        val shape = RoundedCornerShape(16.dp)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .background(if (n.read) BnbColors.White else Color(0xFFFFF4E0), shape)
                                .border(1.5.dp, if (n.read) BnbColors.Line else BnbColors.Orange.copy(alpha = 0.5f), shape)
                                .clickable(role = Role.Button) { onOpen(n) }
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
                        }
                    }
                }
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
