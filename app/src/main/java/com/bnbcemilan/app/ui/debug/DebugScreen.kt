package com.bnbcemilan.app.ui.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.bnbcemilan.app.AppContainer
import com.bnbcemilan.app.BuildConfig
import com.bnbcemilan.app.core.Money
import com.bnbcemilan.app.data.repo.CatalogStatus
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.launch

/** Layar DEBUG sementara Fase 3 (hanya build debug): bukti app bisa bicara ke server. Dibuang di Fase 4. */
@Composable
fun DebugScreen(container: AppContainer) {
    val state by container.catalogRepo.state.collectAsState()
    val cart by container.cartStore.entries.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { container.catalogRepo.refresh() }

    val statusText = when {
        state.refreshing && state.status == CatalogStatus.LOADING -> "MEMUAT…"
        state.status == CatalogStatus.READY -> "TERHUBUNG"
        state.status == CatalogStatus.ERROR -> "GAGAL"
        else -> "MEMUAT…"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BnbColors.Cream)
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(16.dp),
    ) {
        Text("Debug · Fase 3 (data layer)", style = MaterialTheme.typography.titleLarge, color = BnbColors.Olive)
        Text("Server: ${BuildConfig.API_BASE_URL}", style = MaterialTheme.typography.bodySmall, color = BnbColors.Muted)
        Spacer(Modifier.height(8.dp))
        Text("Status: $statusText", style = MaterialTheme.typography.titleMedium, color = BnbColors.Dark)
        state.error?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB3261E))
        }
        Text(
            "Produk: ${state.products.size} · Kategori: ${state.categories.size} · " +
                "BestSeller: ${if (state.bestSellerReady) "aktif" else "mati"} · Keranjang: ${cart.size} baris",
            style = MaterialTheme.typography.bodySmall,
            color = BnbColors.Muted,
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = { scope.launch { container.catalogRepo.refresh() } }, enabled = !state.refreshing) {
            Text(if (state.refreshing) "Memuat…" else "Muat ulang")
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            items(state.products, key = { it.id }) { p ->
                Column(Modifier.fillMaxWidth()) {
                    Row { Text(p.name, style = MaterialTheme.typography.titleSmall, color = BnbColors.Dark) }
                    val extras = buildList {
                        add(Money.formatRp(p.price))
                        if (p.isSold) add("HABIS")
                        p.bestSeller?.let { add("BS#$it") }
                        p.sold?.let { add(Money.soldText(it)) }
                        if (p.ratingCount != null && p.ratingCount > 0) add("★ ${p.ratingAvg} (${p.ratingCount})")
                        if (p.variantGroups.isNotEmpty()) add("${p.variantGroups.size} grup variasi")
                    }
                    Text(extras.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = BnbColors.Muted)
                }
            }
        }
    }
}
