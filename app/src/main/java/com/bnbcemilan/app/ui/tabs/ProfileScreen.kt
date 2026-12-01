package com.bnbcemilan.app.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors

/** Halaman Profil sementara: isinya menyusul. */
@Composable
fun ProfileScreen(bottomSpace: Dp, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(bottom = bottomSpace, start = 32.dp, end = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(BnbIcons.User, contentDescription = null, tint = BnbColors.Olive, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(12.dp))
        Text("Profil", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark)
        Spacer(Modifier.height(4.dp))
        Text("Halaman ini segera hadir.", fontSize = 14.sp, color = BnbColors.Muted, textAlign = TextAlign.Center)
    }
}
