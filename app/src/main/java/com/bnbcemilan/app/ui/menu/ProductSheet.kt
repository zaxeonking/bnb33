package com.bnbcemilan.app.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.core.DateText
import com.bnbcemilan.app.core.Money
import com.bnbcemilan.app.data.api.ProductReview
import com.bnbcemilan.app.domain.MenuRules
import com.bnbcemilan.app.domain.model.Product
import com.bnbcemilan.app.ui.components.BnbButton
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.CancellationException

private sealed interface ReviewsState {
    data object Loading : ReviewsState
    data object Failed : ReviewsState
    data class Loaded(val reviews: List<ProductReview>) : ReviewsState
}

/** Detail produk: ringkasan rating + daftar ulasan (GET /api/reviews?product_id=). Port openDetail. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductSheet(
    product: Product,
    loadReviews: suspend (String) -> List<ProductReview>,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    var state by remember(product.id) { mutableStateOf<ReviewsState>(ReviewsState.Loading) }
    LaunchedEffect(product.id) {
        state = ReviewsState.Loading
        state = try {
            ReviewsState.Loaded(loadReviews(product.id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ReviewsState.Failed
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BnbColors.Cream,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            Text(product.name, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = BnbColors.OliveDeep)
            Text(
                Money.formatRp(product.price) + (if (product.desc.isNotEmpty()) " · " + product.desc else ""),
                fontSize = 13.sp, lineHeight = 19.sp, color = BnbColors.Muted, modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
            )

            LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (product.ratingCount != null) item(key = "sum") { RatingSummary(product) }
                when (val s = state) {
                    ReviewsState.Loading -> item(key = "loading") { Hint("Memuat ulasan…") }
                    ReviewsState.Failed -> item(key = "failed") { Hint("Ulasan belum bisa dimuat.") }
                    is ReviewsState.Loaded ->
                        if (s.reviews.isEmpty()) item(key = "empty") { Hint("Belum ada ulasan untuk produk ini.") }
                        else items(s.reviews.size) { i -> ReviewItem(s.reviews[i]) }
                }
            }

            if (!product.isSold) {
                BnbButton(
                    text = "+ Tambah ke Keranjang",
                    onClick = onAdd,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun RatingSummary(p: Product) {
    val count = p.ratingCount ?: 0
    val avg = p.ratingAvg ?: 0.0
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .background(BnbColors.White, shape)
            .border(1.5.dp, BnbColors.Line, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            if (count > 0) MenuRules.ratingText(avg) else "–",
            fontSize = 32.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, color = BnbColors.OliveDeep,
        )
        Column {
            Text(
                MenuRules.stars(if (count > 0) Math.round(avg).toInt() else 0),
                color = BnbColors.Orange, fontSize = 16.sp, letterSpacing = 1.sp,
            )
            Text(if (count > 0) "$count ulasan" else "Belum ada ulasan", fontSize = 12.sp, color = BnbColors.Muted)
        }
    }
}

@Composable
private fun ReviewItem(r: ProductReview) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .background(BnbColors.White, shape)
            .border(1.dp, BnbColors.Line, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                MenuRules.stars(r.rating),
                color = BnbColors.Orange, fontSize = 13.sp, letterSpacing = 1.sp,
                modifier = Modifier.semantics { contentDescription = "Rating ${r.rating} dari 5" },
            )
            Text(DateText.shortFromIso(r.createdAt), fontSize = 12.sp, color = BnbColors.Muted)
        }
        r.comment?.takeIf { it.isNotBlank() }?.let {
            Text(it, fontSize = 13.5.sp, lineHeight = 19.sp, color = BnbColors.Dark, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, fontSize = 13.sp, color = BnbColors.Muted, modifier = Modifier.padding(vertical = 6.dp))
}
