package com.bnbcemilan.app.ui.menu

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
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
import com.bnbcemilan.app.ui.components.insetSurface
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

    // Petunjuk pilih: bila belum ada yang dipilih ~1,5 dtk, chip berdenyut satu per satu (kiri dulu, jeda 0,9 dtk, lalu kanan).
    var pulsing by remember(product.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    val nothingPicked = selected.all { it == null }
    LaunchedEffect(product.id, nothingPicked) {
        pulsing = null
        if (!nothingPicked || groups.isEmpty() || product.isSold) return@LaunchedEffect
        delay(1500)
        val options = groups.first().options
        options.indices.forEach { oi ->
            pulsing = 0 to oi
            delay(360)          // naik lalu turun
            pulsing = null
            if (oi < options.lastIndex) delay(900)
        }
    }

    val choice = if (groups.isEmpty()) null else VariantPick.choice(selected)
    val option = choice?.let { catalog.option(product, it) }
    val valid = !product.isSold && (groups.isEmpty() || option != null)
    val unit = catalog.unitPrice(product, option)
    val total = unit * qty

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BnbColors.Cream,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState(), flingBehavior = com.bnbcemilan.app.ui.components.rememberLenisFling()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Kartu utama: nama, rating, harga, deskripsi, tombol tutup.
                SheetCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                product.name,
                                fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 28.sp, color = BnbColors.Dark,
                            )
                            if (MenuRules.hasRating(product)) {
                                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(BnbIcons.StarFilled, contentDescription = null, tint = BnbColors.Orange, modifier = Modifier.size(16.dp))
                                    Text(
                                        MenuRules.ratingText(product.ratingAvg ?: 0.0),
                                        fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BnbColors.Dark,
                                        modifier = Modifier.padding(start = 4.dp),
                                    )
                                    Text(" (${product.ratingCount} ulasan)", fontSize = 13.sp, color = BnbColors.Muted)
                                }
                            }
                        }
                        Box(
                            Modifier
                                .padding(start = 10.dp)
                                .size(40.dp)
                                .background(BnbColors.Cream, CircleShape)
                                .border(1.5.dp, CardBorder, CircleShape)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onDismiss)
                                .semantics { contentDescription = "Tutup" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(BnbIcons.Close, contentDescription = null, tint = BnbColors.Dark, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        Money.formatRp(if (option != null) unit else product.price),
                        fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = BnbColors.OliveDeep,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                    if (product.desc.isNotEmpty()) {
                        Text(
                            product.desc,
                            fontSize = 14.sp, lineHeight = 20.sp, color = BnbColors.Muted,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }

                // Satu kartu untuk semua grup variasi + jumlah.
                if (groups.isNotEmpty() || !product.isSold) {
                    SheetCard {
                        groups.forEachIndexed { gi, g ->
                            if (gi > 0) Spacer(Modifier.height(16.dp))
                            Text(
                                if (multi) g.title else VariantPick.title(product) + ":",
                                fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.Dark,
                                modifier = Modifier.padding(bottom = 10.dp),
                            )
                            FlowRow(
                                Modifier.fillMaxWidth().selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                g.options.forEachIndexed { oi, o ->
                                    VariantChip(
                                        option = o,
                                        pulse = pulsing == (gi to oi),
                                        selected = selected.getOrNull(gi) == o.id,
                                        onSelect = { if (gi < selected.size) selected[gi] = o.id },
                                    )
                                }
                            }
                        }
                        if (!product.isSold) {
                            if (groups.isNotEmpty()) Spacer(Modifier.height(16.dp))
                            QtyStepper(
                                qty = qty,
                                onChange = { qty = it.coerceIn(1, StoreConfig.MAX_QTY) },
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }
                    }
                }

                ReviewsSection(state)
            }

            val label = when {
                product.isSold -> "Belum tersedia"
                !valid -> if (multi) "Pilih semua variasi dulu" else "Pilih salah satu dulu"
                else -> "Tambah ke Keranjang · " + Money.formatRp(total)
            }
            val buttonShape = RoundedCornerShape(22.dp)
            Row(
                Modifier
                    .padding(top = 14.dp)
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 58.dp)
                    .then(
                        if (valid) Modifier.shadow(6.dp, buttonShape, clip = false, ambientColor = Color(0x40435524), spotColor = Color(0x40435524))
                        else Modifier
                    )
                    .background(
                        if (valid) Brush.verticalGradient(listOf(BnbColors.Olive, BnbColors.OliveDeep))
                        else Brush.verticalGradient(listOf(BnbColors.OliveDeep.copy(alpha = 0.4f), BnbColors.OliveDeep.copy(alpha = 0.4f))),
                        buttonShape,
                    )
                    .clip(buttonShape)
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

/** Warna garis kartu/kontrol di sheet: zaitun tipis supaya kartu terlihat jelas di atas latar krem. */
private val CardBorder = BnbColors.Olive.copy(alpha = 0.32f)

/** Kartu putih bergaris dengan bayangan lembut, pembungkus tiap bagian sheet. */
@Composable
private fun SheetCard(
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .fillMaxWidth()
            .shadow(2.dp, shape, clip = false, ambientColor = Color(0x1A2D2D2D), spotColor = Color(0x1A2D2D2D))
            .background(BnbColors.White, shape)
            .border(1.5.dp, CardBorder, shape)
            .padding(16.dp),
        horizontalAlignment = horizontalAlignment,
        content = content,
    )
}

@Composable
private fun VariantChip(option: VariantOption, selected: Boolean, onSelect: () -> Unit, pulse: Boolean = false) {
    val shape = RoundedCornerShape(999.dp)
    val scale by animateFloatAsState(if (pulse && !selected) 1.09f else 1f, tween(180), label = "chipPulse")
    val text = buildString {
        option.icon?.takeIf { it.isNotEmpty() }?.let { append(it).append(' ') }
        append(option.label)
        option.price?.let { append(" · ").append(Money.formatRp(it)) }
    }
    Row(
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .defaultMinSize(minHeight = 44.dp)
            .insetSurface(
                shape = shape,
                fill = if (selected) BnbColors.OliveDeep else BnbColors.Cream,
                borderWidth = if (selected) 2.dp else 1.5.dp,
                depth = if (selected) 1.4f else 1f,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (selected) {
            Icon(BnbIcons.Check, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(16.dp))
        }
        Text(
            text,
            fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            color = if (selected) BnbColors.White else BnbColors.Dark,
        )
    }
}

@Composable
private fun QtyStepper(qty: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    // Satu pil cekung: tombol kurang, angka, dan tombol tambah menyatu di dalam satu border.
    Row(
        modifier
            .insetSurface(RoundedCornerShape(999.dp), BnbColors.Cream, borderWidth = 1.5.dp)
            .padding(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton("−", "Kurangi jumlah", enabled = qty > 1) { onChange(qty - 1) }
        Text(
            qty.toString(),
            fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.Dark,
            textAlign = TextAlign.Center, modifier = Modifier.width(52.dp).semantics { contentDescription = "Jumlah $qty" },
        )
        StepButton("+", "Tambah jumlah", enabled = qty < StoreConfig.MAX_QTY) { onChange(qty + 1) }
    }
}

@Composable
private fun StepButton(symbol: String, desc: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            // Border sendiri per tombol, di dalam border pil.
            .background(BnbColors.White, CircleShape)
            .border(1.5.dp, if (enabled) BnbColors.OliveDeep else BnbColors.Line, CircleShape)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            symbol, fontSize = 26.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold,
            color = if (enabled) BnbColors.OliveDeep else Color(0xFFCFC7B8),
        )
    }
}

@Composable
private fun ReviewsSection(state: ReviewsState) {
    SheetCard {
        Text("Ulasan", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.Dark)
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (state) {
                ReviewsState.Loading -> com.bnbcemilan.app.ui.components.ReviewsSkeleton()
                ReviewsState.Failed -> Hint("Ulasan belum bisa dimuat.")
                is ReviewsState.Loaded ->
                    if (state.reviews.isEmpty()) Hint("Belum ada ulasan untuk produk ini.")
                    else state.reviews.forEach { ReviewItem(it) }
            }
        }
    }
}

@Composable
private fun ReviewItem(r: ProductReview) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .background(BnbColors.Cream, shape)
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
