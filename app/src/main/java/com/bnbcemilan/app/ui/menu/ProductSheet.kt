package com.bnbcemilan.app.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.core.DateText
import com.bnbcemilan.app.core.Money
import com.bnbcemilan.app.core.StoreConfig
import com.bnbcemilan.app.data.api.ProductReview
import com.bnbcemilan.app.domain.Catalog
import com.bnbcemilan.app.domain.MenuRules
import com.bnbcemilan.app.domain.VariantPick
import com.bnbcemilan.app.domain.model.Product
import com.bnbcemilan.app.domain.model.VariantOption
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.components.StarRow
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.CancellationException

private sealed interface ReviewsState {
    data object Loading : ReviewsState
    data object Failed : ReviewsState
    data class Loaded(val reviews: List<ProductReview>) : ReviewsState
}

/**
 * Tambah [qty] kali ke keranjang lewat [add] (satu per satu, aturan keranjang tetap dipakai).
 * Mengembalikan jumlah yang berhasil masuk; berhenti di penolakan pertama (mis. keranjang penuh).
 */
internal suspend fun addMany(
    qty: Int,
    productId: String,
    optionId: String?,
    add: suspend (productId: String, optionId: String?) -> Boolean,
): Int {
    var added = 0
    repeat(qty) { if (add(productId, optionId)) added++ else return added }
    return added
}

/** Teks toast setelah menambah [qty] item. */
internal fun addedToast(catalog: Catalog, p: Product, optionId: String?, qty: Int): String {
    val base = if (optionId != null) VariantPick.addedText(catalog, p, optionId)
    else MenuRules.displayName(p) + " ditambahkan ✓"
    return if (qty > 1) base.replace(" ditambahkan ✓", " ×$qty ditambahkan ✓") else base
}

/**
 * Sheet produk: judul, rating, harga, deskripsi, pilihan variasi (chip), jumlah, tombol tambah.
 * Dipakai untuk ketuk produk maupun ketuk tombol tambah. Ulasan ada di bagian bawah isi.
 * [onConfirm] menerima optionId gabungan ("goreng+pedas", null bila tanpa variasi) dan jumlah.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductSheet(
    product: Product,
    catalog: Catalog,
    loadReviews: suspend (String) -> List<ProductReview>,
    onConfirm: (optionId: String?, qty: Int) -> Unit,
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

    val groups = product.variantGroups
    val multi = groups.size > 1
    val selected = remember(product.id) { mutableStateListOf<String?>().apply { repeat(groups.size) { add(null) } } }
    var qty by remember(product.id) { mutableIntStateOf(1) }

    val choice = if (groups.isEmpty()) null else VariantPick.choice(selected)
    val option = choice?.let { catalog.option(product, it) }
    val valid = !product.isSold && (groups.isEmpty() || option != null)
    val unit = catalog.unitPrice(product, option)
    val total = unit * qty

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BnbColors.Cream,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Text(
                    product.name,
                    fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 28.sp, color = BnbColors.Dark,
                )
                if (MenuRules.hasRating(product)) {
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(BnbIcons.Star, contentDescription = null, tint = BnbColors.Orange, modifier = Modifier.size(16.dp))
                        Text(
                            MenuRules.ratingText(product.ratingAvg ?: 0.0),
                            fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BnbColors.Dark,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                        Text(
                            " (${product.ratingCount} ulasan)",
                            fontSize = 13.sp, color = BnbColors.Muted,
                        )
                    }
                }
                Text(
                    Money.formatRp(if (option != null) unit else product.price),
                    fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = BnbColors.OliveDeep,
                    modifier = Modifier.padding(top = 10.dp),
                )
                if (product.desc.isNotEmpty()) {
                    Text(
                        product.desc,
                        fontSize = 14.sp, lineHeight = 20.sp, color = BnbColors.Muted,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                groups.forEachIndexed { gi, g ->
                    Text(
                        if (multi) g.title else VariantPick.title(product) + ":",
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark,
                        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
                    )
                    FlowRow(
                        Modifier.fillMaxWidth().selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        g.options.forEach { o ->
                            VariantChip(
                                option = o,
                                selected = selected.getOrNull(gi) == o.id,
                                onSelect = { if (gi < selected.size) selected[gi] = o.id },
                            )
                        }
                    }
                }

                if (!product.isSold) {
                    QtyStepper(
                        qty = qty,
                        onChange = { qty = it.coerceIn(1, StoreConfig.MAX_QTY) },
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 20.dp),
                    )
                }

                ReviewsSection(state)
            }

            val label = when {
                product.isSold -> "Belum tersedia"
                !valid -> if (multi) "Pilih semua variasi dulu" else "Pilih salah satu dulu"
                else -> "Tambah ke Keranjang · " + Money.formatRp(total)
            }
            Row(
                Modifier
                    .padding(top = 14.dp)
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 54.dp)
                    .background(if (valid) BnbColors.OliveDeep else BnbColors.OliveDeep.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(enabled = valid, role = Role.Button) { onConfirm(choice, qty) }
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (valid) {
                    Icon(BnbIcons.Cart, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(22.dp))
                    Box(Modifier.width(10.dp))
                }
                Text(label, color = BnbColors.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun VariantChip(option: VariantOption, selected: Boolean, onSelect: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    val text = buildString {
        option.icon?.takeIf { it.isNotEmpty() }?.let { append(it).append(' ') }
        append(option.label)
        option.price?.let { append(" · ").append(Money.formatRp(it)) }
    }
    Box(
        Modifier
            .defaultMinSize(minHeight = 40.dp)
            .background(if (selected) BnbColors.OliveDeep else BnbColors.White, shape)
            .border(1.5.dp, if (selected) BnbColors.OliveDeep else BnbColors.Line, shape)
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            color = if (selected) BnbColors.White else BnbColors.Dark,
        )
    }
}

@Composable
private fun QtyStepper(qty: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        StepButton("−", "Kurangi jumlah", enabled = qty > 1) { onChange(qty - 1) }
        Text(
            qty.toString(),
            fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark,
            textAlign = TextAlign.Center, modifier = Modifier.width(44.dp).semantics { contentDescription = "Jumlah $qty" },
        )
        StepButton("+", "Tambah jumlah", enabled = qty < StoreConfig.MAX_QTY) { onChange(qty + 1) }
    }
}

@Composable
private fun StepButton(symbol: String, desc: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .background(BnbColors.White, CircleShape)
            .border(1.5.dp, BnbColors.Line, CircleShape)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            symbol, fontSize = 22.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold,
            color = if (enabled) BnbColors.OliveDeep else Color(0xFFCFC7B8),
        )
    }
}

@Composable
private fun ReviewsSection(state: ReviewsState) {
    Column(Modifier.padding(top = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Ulasan", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark)
        when (state) {
            ReviewsState.Loading -> Hint("Memuat ulasan…")
            ReviewsState.Failed -> Hint("Ulasan belum bisa dimuat.")
            is ReviewsState.Loaded ->
                if (state.reviews.isEmpty()) Hint("Belum ada ulasan untuk produk ini.")
                else state.reviews.forEach { ReviewItem(it) }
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
            StarRow(
                filled = MenuRules.starCount(r.rating),
                size = 14.dp,
                gap = 1.dp,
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
    Text(text, fontSize = 13.sp, color = BnbColors.Muted, modifier = Modifier.padding(vertical = 4.dp))
}
