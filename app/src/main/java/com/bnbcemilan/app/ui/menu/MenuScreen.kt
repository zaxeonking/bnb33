package com.bnbcemilan.app.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import com.bnbcemilan.app.ui.icons.BnbIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.data.api.ProductReview
import com.bnbcemilan.app.data.repo.CatalogState
import com.bnbcemilan.app.data.repo.CatalogStatus
import com.bnbcemilan.app.domain.MenuChip
import com.bnbcemilan.app.domain.EmptyIcon
import com.bnbcemilan.app.domain.MenuRules
import com.bnbcemilan.app.domain.MenuSection
import com.bnbcemilan.app.domain.MenuView
import com.bnbcemilan.app.domain.model.Product
import com.bnbcemilan.app.ui.components.ErrorState
import com.bnbcemilan.app.ui.components.LoadingState
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Kolom daftar sesuai lebar: 1 (ponsel), 2 (≥700dp), 3 (≥1100dp). Tiap kartu berbentuk satu baris. */
internal fun gridColumns(width: Dp): Int = when {
    width >= 1100.dp -> 3
    width >= 700.dp -> 2
    else -> 1
}

/** Chip "Semua" selalu ada; kategori tak sah → Semua. */
internal fun menuCategory(current: String, categories: List<com.bnbcemilan.app.domain.model.Category>, bestSellerReady: Boolean): String = when {
    current == MenuRules.ALL_CAT -> MenuRules.ALL_CAT
    current == MenuRules.BS_CAT && bestSellerReady -> current
    categories.any { it.id == current } -> current
    else -> MenuRules.ALL_CAT
}

/**
 * Tab Menu: pencarian, chip kategori, grid produk per kategori, sheet variasi & detail.
 * [addToCart] mengembalikan false bila ditolak (mis. keranjang penuh).
 */
@Composable
fun MenuScreen(
    state: CatalogState,
    onRetry: () -> Unit,
    addToCart: suspend (productId: String, optionId: String?) -> Boolean,
    loadReviews: suspend (String) -> List<ProductReview>,
    showToast: (String) -> Unit,
    onBack: () -> Unit,
    bottomSpace: Dp,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val catalog = remember(state.products) { state.catalog }

    var query by rememberSaveable { mutableStateOf("") }
    var debounced by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(query) {
        if (query.isNotBlank()) delay(200)
        debounced = query
    }

    var category by rememberSaveable { mutableStateOf(MenuRules.ALL_CAT) }
    val safeCategory = menuCategory(category, state.categories, state.bestSellerReady)
    LaunchedEffect(safeCategory) { if (category != safeCategory) category = safeCategory }

    var detailId by rememberSaveable { mutableStateOf<String?>(null) }

    val chips = remember(state.categories, state.bestSellerReady) {
        val all = MenuRules.chips(state.categories, state.bestSellerReady)
        all.filter { it.id == MenuRules.ALL_CAT } + all.filter { it.id != MenuRules.ALL_CAT }
    }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val view = remember(state.products, state.categories, safeCategory, debounced, state.bestSellerFill) {
        MenuRules.view(state.products, state.categories, safeCategory, debounced, state.bestSellerFill)
    }

    val listState = rememberLazyListState()
    val chipState = rememberLazyListState()
    // Ganti kategori/pencarian → kembali ke awal daftar (keepMenuInView). Tidak dijalankan saat tab dibuka ulang.
    val filterKey = "$safeCategory|$debounced"
    var lastFilter by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(filterKey) {
        if (lastFilter.isNotEmpty() && lastFilter != filterKey && listState.firstVisibleItemIndex > 0) {
            listState.animateScrollToItem(0)
        }
        lastFilter = filterKey
    }
    LaunchedEffect(safeCategory, chips) {
        val idx = chips.indexOfFirst { it.id == safeCategory }
        if (idx >= 0) chipState.animateScrollToItem((idx - 1).coerceAtLeast(0))
    }

    fun handleAdd(productId: String) {
        val p = catalog.product(productId) ?: return
        val name = MenuRules.displayName(p)
        if (p.isSold) {
            showToast("$name belum tersedia")
            return
        }
        detailId = p.id
    }

    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 1200.dp).fillMaxWidth()) {
            MenuTopBar(
                searchOpen = searchOpen || query.isNotEmpty(),
                onBack = onBack,
                onToggleSearch = {
                    if (searchOpen || query.isNotEmpty()) { query = ""; searchOpen = false; focus.clearFocus() } else searchOpen = true
                },
            )
            if (searchOpen || query.isNotEmpty()) {
                SearchField(
                    value = query,
                    onChange = { query = it },
                    onSearch = { focus.clearFocus() },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            LazyRow(
                state = chipState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(chips, key = { _, c -> c.id }) { _, c ->
                    CategoryChip(c, active = c.id == safeCategory, onClick = {
                        if (c.id != safeCategory) category = c.id
                    })
                }
            }
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val contentWidth = if (maxWidth > 1200.dp) 1200.dp else maxWidth
            val columns = gridColumns(contentWidth)
            when {
                state.products.isEmpty() && state.status == CatalogStatus.ERROR -> Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ErrorState(
                        message = state.error ?: "Periksa koneksi internet lalu coba lagi.",
                        onRetry = onRetry,
                        retrying = state.refreshing,
                    )
                }
                state.products.isEmpty() && state.status == CatalogStatus.LOADING -> LoadingState("Memuat menu…")
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(top = 6.dp, bottom = bottomSpace + 16.dp),
                ) {
                    when (view) {
                        is MenuView.Empty -> item(key = "empty") {
                            EmptyBox(view, Modifier.widthIn(max = 1200.dp).fillMaxWidth().padding(horizontal = 16.dp))
                        }
                        is MenuView.Sections -> view.sections.forEach { section ->
                            sectionItems(section, columns, onOpen = { detailId = it }, onAdd = { handleAdd(it) })
                        }
                    }
                }
            }
        }
    }

    detailId?.let { id ->
        val p = catalog.product(id)
        if (p == null) {
            LaunchedEffect(id) { detailId = null }
        } else {
            ProductSheet(
                product = p,
                catalog = catalog,
                loadReviews = loadReviews,
                onConfirm = { optionId, qty ->
                    scope.launch {
                        val added = addMany(qty, p.id, optionId, addToCart)
                        detailId = null
                        showToast(if (added > 0) addedToast(catalog, p, optionId, added) else "Keranjang sudah penuh")
                    }
                },
                onDismiss = { detailId = null },
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.sectionItems(
    section: MenuSection,
    columns: Int,
    onOpen: (String) -> Unit,
    onAdd: (String) -> Unit,
) {
    val wrap = Modifier.widthIn(max = 1200.dp).fillMaxWidth().padding(horizontal = 16.dp)
    item(key = "h:${section.id}") {
        Row(
            wrap.padding(bottom = if (section.subtitle != null) 4.dp else 12.dp).semantics { heading() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                BnbIcons.forCategory(section.id, section.title, section.isBestSeller),
                contentDescription = null,
                tint = if (section.isBestSeller) BnbColors.Orange else BnbColors.OliveDeep,
                modifier = Modifier.size(24.dp),
            )
            Text(
                section.title,
                fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                color = BnbColors.Dark,
            )
        }
    }
    section.subtitle?.let { sub ->
        item(key = "s:${section.id}") {
            Text(sub, fontSize = 13.sp, color = BnbColors.Muted, modifier = wrap.padding(bottom = 12.dp))
        }
    }
    if (section.isBestSeller && section.products.isEmpty()) {
        item(key = "bsempty") { BestSellerEmpty(wrap) }
    } else {
        val rows = section.products.chunked(columns)
        rows.forEachIndexed { ri, row ->
            item(key = "r:${section.id}:$ri:${row.joinToString(",") { it.id }}") {
                ProductRow(row, columns, section, onOpen, onAdd, wrap.padding(bottom = 12.dp))
            }
        }
    }
    item(key = "g:${section.id}") { Spacer(Modifier.height(14.dp)) }
}

/** Satu baris grid; semua kartu dalam baris setinggi kartu tertinggi (seperti CSS grid). */
@Composable
private fun ProductRow(
    row: List<Product>,
    columns: Int,
    section: MenuSection,
    onOpen: (String) -> Unit,
    onAdd: (String) -> Unit,
    modifier: Modifier,
) {
    Row(modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        row.forEach { p ->
            MenuRowCard(
                product = p,
                placeholderIcon = BnbIcons.forCategory(p.category, p.category, false),
                onOpen = { onOpen(p.id) },
                onAdd = { onAdd(p.id) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, onSearch: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(BnbColors.White.copy(alpha = 0.92f), shape)
            .border(1.dp, BnbColors.Line, shape)
            .padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(BnbIcons.Search, contentDescription = null, tint = BnbColors.Dark, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text("Cari makanan favoritmu...", fontSize = 15.sp, color = BnbColors.Muted, maxLines = 1)
            BasicTextField(
                value = value,
                onValueChange = { onChange(it.take(60)) },
                singleLine = true,
                textStyle = TextStyle(fontSize = 15.sp, color = BnbColors.Dark),
                cursorBrush = SolidColor(BnbColors.Orange),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Cari makanan" },
            )
        }
        if (value.isNotEmpty()) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { onChange("") }
                    .semantics { contentDescription = "Hapus pencarian" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(BnbIcons.Close, contentDescription = null, tint = BnbColors.Muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CategoryChip(chip: MenuChip, active: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    val bg = if (active) BnbColors.OliveDeep else BnbColors.White
    val fg = if (active) BnbColors.White else BnbColors.Dark
    Row(
        Modifier
            .defaultMinSize(minHeight = 42.dp)
            .background(bg, shape)
            .border(1.5.dp, if (active) BnbColors.OliveDeep else BnbColors.Line, shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = active }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (chip.isBestSeller) {
            Icon(BnbIcons.Flame, contentDescription = null, tint = if (active) BnbColors.White else BnbColors.Orange, modifier = Modifier.size(16.dp))
        }
        Text(chip.name, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun EmptyBox(empty: MenuView.Empty, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .background(BnbColors.White, shape)
            .border(1.5.dp, BnbColors.Line, shape)
            .padding(horizontal = 16.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(if (empty.icon == EmptyIcon.SEARCH) BnbIcons.Search else BnbIcons.Menu, contentDescription = null, tint = BnbColors.Muted, modifier = Modifier.size(40.dp))
        Text(
            empty.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
        )
        if (empty.text.isNotEmpty()) {
            Text(empty.text, fontSize = 14.sp, lineHeight = 20.sp, color = BnbColors.Muted, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun BestSellerEmpty(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .background(BnbColors.White, shape)
            .border(1.5.dp, BnbColors.Orange.copy(alpha = 0.35f), shape)
            .padding(horizontal = 16.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(BnbIcons.Flame, contentDescription = null, tint = BnbColors.Orange, modifier = Modifier.size(36.dp))
        Text(
            MenuRules.BS_EMPTY_TITLE, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark,
            modifier = Modifier.padding(top = 6.dp),
        )
        Text(
            MenuRules.BS_EMPTY_TEXT, fontSize = 12.5.sp, lineHeight = 18.sp, color = BnbColors.Muted,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** Bilah judul layar Menu: panah kembali, judul di tengah, tombol cari (atau tutup) di kanan. */
@Composable
private fun MenuTopBar(searchOpen: Boolean, onBack: () -> Unit, onToggleSearch: () -> Unit) {
    Box(
        Modifier
            .statusBarsPadding()
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 8.dp),
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = "Kembali ke Beranda" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(BnbIcons.Back, contentDescription = null, tint = BnbColors.OliveDeep, modifier = Modifier.size(22.dp))
        }
        Text(
            "Menu",
            modifier = Modifier.align(Alignment.Center).semantics { heading() },
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = BnbColors.OliveDeep,
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onToggleSearch)
                .semantics { contentDescription = if (searchOpen) "Tutup pencarian" else "Cari menu" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (searchOpen) BnbIcons.Close else BnbIcons.Search, contentDescription = null, tint = BnbColors.OliveDeep, modifier = Modifier.size(22.dp))
        }
    }
}
