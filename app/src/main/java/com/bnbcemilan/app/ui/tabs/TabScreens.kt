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
import com.bnbcemilan.app.data.repo.CatalogState
import com.bnbcemilan.app.data.repo.CatalogStatus
import com.bnbcemilan.app.ui.components.ErrorState
import com.bnbcemilan.app.ui.components.LoadingState
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.theme.BnbColors

/**
 * Tab Menu sementara (Fase 4): membuktikan keadaan memuat / gagal ("Coba lagi") / siap.
 * Daftar menu, pencarian, dan kategori dibuat di Fase 5.
 */
@Composable
fun MenuTabPlaceholder(state: CatalogState, onRetry: () -> Unit, bottomSpace: Dp, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            state.status == CatalogStatus.READY -> ComingSoon(
                title = "Menu",
                text = "Katalog terhubung: ${state.products.size} produk, ${state.categories.size} kategori. " +
                    "Daftar menu hadir di Fase 5.",
            )
            state.status == CatalogStatus.ERROR -> ErrorState(
                message = state.error ?: "Periksa koneksi internet lalu coba lagi.",
                onRetry = onRetry,
                retrying = state.refreshing,
            )
            else -> LoadingState("Memuat menu…")
        }
        Spacer(Modifier.height(bottomSpace))
    }
}

@Composable
fun CartTabPlaceholder(bottomSpace: Dp, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        ComingSoon("Keranjang", "Isi keranjang dan checkout hadir di Fase 6.")
        Spacer(Modifier.height(bottomSpace))
    }
}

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
