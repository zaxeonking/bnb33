package com.bnbcemilan.app.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.theme.BnbColors

@Composable
fun OrdersTabPlaceholder(bottomSpace: Dp, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        ComingSoon("Pesanan Saya", "Status dan riwayat pesanan hadir di Fase 7.")
        Spacer(Modifier.height(bottomSpace))
    }
}

@Composable
private fun ComingSoon(title: String, text: String) {
    Column(
        Modifier.wrapWidth(520.dp).padding(top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = BnbColors.OliveDeep, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(text, fontSize = 14.sp, lineHeight = 21.sp, color = BnbColors.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}
