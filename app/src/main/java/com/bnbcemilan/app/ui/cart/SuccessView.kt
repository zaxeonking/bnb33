package com.bnbcemilan.app.ui.cart

import androidx.compose.foundation.layout.Box
import com.bnbcemilan.app.ui.icons.BnbIcons
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.core.Money
import com.bnbcemilan.app.domain.PayMethod
import com.bnbcemilan.app.domain.PaySummary
import com.bnbcemilan.app.domain.Payment
import com.bnbcemilan.app.ui.components.BnbButton
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.theme.BnbColors

/** Layar "Pesanan Dikirim" (angka pembayaran dari server bila tersedia). */
@Composable
internal fun SuccessView(
    info: SuccessInfo,
    onOpenWhatsApp: () -> Unit,
    onCopyReceipt: () -> Unit,
    onGoMenu: () -> Unit,
    bottomSpace: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState(), flingBehavior = com.bnbcemilan.app.ui.components.rememberLenisFling()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.wrapWidth(520.dp).padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(72.dp).background(BnbColors.OliveDeep, CircleShape), contentAlignment = Alignment.Center) {
                Icon(BnbIcons.Check, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(38.dp))
            }
            Text(
                "Terima kasih, ${info.name}!",
                fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.OliveDeep,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
            )
            Text(
                "Pesananmu sudah disiapkan. Jika WhatsApp belum terbuka atau pesan belum terkirim, tekan tombol di bawah.",
                fontSize = 14.sp, lineHeight = 21.sp, color = BnbColors.Muted, textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 18.dp),
            )
            PaySummaryCard(info.pay)
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BnbButton("Buka WhatsApp Lagi", onOpenWhatsApp, Modifier.fillMaxWidth(), color = BnbColors.Olive)
                GhostButton("Salin Struk", onCopyReceipt, Modifier.fillMaxWidth())
                GhostButton("Kembali ke Menu", onGoMenu, Modifier.fillMaxWidth())
            }
        }
        // Ruang untuk tab bar melayang, supaya tombol terbawah bisa di-scroll sampai terlihat penuh.
        Spacer(Modifier.height(bottomSpace + 16.dp))
    }
}

@Composable
private fun PaySummaryCard(p: PaySummary) {
    SummaryCard {
        if (p.method == PayMethod.QRIS) {
            PayRow("Pembayaran", "QRIS \u00B7 ${Money.formatRp(p.total)}")
            PayRow("Status", "Menunggu verifikasi admin")
        } else {
            val mode = if (p.cashMode == Payment.CashMode.EXACT) "Uang pas" else "Uang kembali"
            PayRow("Pembayaran", "Cash \u00B7 $mode")
            PayRow("Uang diberikan", Money.formatRp(p.received))
            PayRow("Kembalian", Money.formatRp(p.change))
            PayRow("Status", "Belum dibayar")
        }
    }
}

@Composable
private fun PayRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, fontSize = 13.5.sp, color = BnbColors.Muted, modifier = Modifier.weight(1f))
        Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark, textAlign = TextAlign.End)
    }
}
