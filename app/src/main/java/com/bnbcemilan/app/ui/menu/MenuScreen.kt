package com.bnbcemilan.app.ui.menu

import com.bnbcemilan.app.ui.components.pressScale

import com.bnbcemilan.app.ui.components.staggerIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import kotlin.math.roundToInt
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import com.bnbcemilan.app.ui.components.HeaderBridge
import com.bnbcemilan.app.ui.components.ScrollToTopButton
import com.bnbcemilan.app.ui.icons.BnbIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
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
import com.bnbcemilan.app.domain.EmptyIcon
import com.bnbcemilan.app.domain.MenuChip
import com.bnbcemilan.app.domain.MenuRules
import com.bnbcemilan.app.domain.MenuSection
import com.bnbcemilan.app.domain.MenuView
import com.bnbcemilan.app.domain.model.Product
import com.bnbcemilan.app.ui.components.ErrorState
import com.bnbcemilan.app.ui.components.MenuGridSkeleton
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Kolom grid sesuai lebar: 2 (ponsel), 3 (≥700dp), 4 (≥1100dp) — sama dengan breakpoint web. */
internal fun gridColumns(width: Dp): Int = when {
    width >= 1100.dp -> 4
    width >= 700.dp -> 3
    else -> 2
}

/** Kategori aktif di tab Menu: Semua Menu selalu sah; Best Seller tanpa data / kategori hilang → Semua Menu. */
internal fun menuCategory(current: String, categories: List<com.bnbcemilan.app.domain.model.Category>, bestSellerReady: Boolean): String = when {
    current == MenuRules.ALL_CAT -> current
    current == MenuRules.BS_CAT && bestSellerReady -> current
    categories.any { it.id == current } -> current
    else -> MenuRules.ALL_CAT
}

/**
 * Tab Menu: pencarian, chip kategori, grid produk per kategori, sheet variasi & detail.
 * [addToCart] mengembalikan false bila ditolak (mis. keranjang penuh).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MenuScreen(
    state: CatalogState,
    onRetry: () -> Unit,
    addToCart: suspend (productId: String, optionId: String?) -> Boolean,
    loadReviews: suspend (String) -> List<ProductReview>,
    showToast: (String) -> Unit,
    bottomSpace: Dp,
    modifier: Modifier = Modifier,
    /** Kategori yang diminta dari luar (mis. tombol ">" di Beranda); dipakai sekali lalu dikosongkan. */
    requestedCategory: String? = null,
    onRequestedCategoryHandled: () -> Unit = {},
    /** True bila dibuka dari kolom cari Beranda: kolom cari langsung aktif dan keyboard muncul. */
    focusSearch: Boolean = false,
    onFocusSearchHandled: () -> Unit = {},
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
    LaunchedEffect(requestedCategory) {
        if (requestedCategory != null) {
            category = requestedCategory
            query = ""
            debounced = ""
            onRequestedCategoryHandled()
        }
    }

    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(focusSearch) {
        if (focusSearch) {
            category = MenuRules.ALL_CAT
            runCatching { searchFocus.requestFocus() }
            onFocusSearchHandled()
        }
    }

    var detailId by rememberSaveable { mutableStateOf<String?>(null) }

    val chips = remember(state.categories, state.bestSellerReady) {
        MenuRules.chips(state.categories, state.bestSellerReady)
    }
    val view = remember(state.products, state.categories, safeCategory, debounced, state.bestSellerFill) {
        MenuRules.view(state.products, state.categories, safeCategory, debounced, state.bestSellerFill)
    }

    val listState = rememberLazyListState()
    val chipState = rememberLazyListState()
    com.bnbcemilan.app.ui.components.ResetOnTabLeave { listState.scrollToItem(0) }
    // Ganti kategori: isi lama memudar keluar, daftar dilompatkan ke awal saat tak terlihat, lalu isi baru
    // memudar masuk (tanpa lompatan, tanpa kartu setengah muncul). Ganti pencarian: tukar langsung tanpa
    // kedip supaya mengetik tetap mulus. Tidak dijalankan saat tab dibuka ulang (state awal = filter awal).
    val filterKey = "$safeCategory|$debounced"
    var committedFilter by remember { mutableStateOf(filterKey) }
    var committedView by remember { mutableStateOf(view) }
    var hasSwitched by remember { mutableStateOf(false) }
    val fade = remember { Animatable(1f) }
    val latestView by rememberUpdatedState(view)
    // Selama filter belum berganti, isi mengikuti data terbaru (mis. segar ulang katalog) dan disimpan
    // sebagai "isi lama" untuk dipudarkan keluar saat kategori berikutnya dipilih.
    val shownView = if (committedFilter == filterKey) view else committedView
    SideEffect { if (committedFilter == filterKey) committedView = view }
    LaunchedEffect(filterKey) {
        if (committedFilter == filterKey) return@LaunchedEffect
        val categoryChanged = committedFilter.substringBefore('|') != safeCategory
        if (categoryChanged) {
            fade.animateTo(0f, tween(110, easing = FastOutSlowInEasing))
            hasSwitched = true
        }
        if (listState.firstVisibleItemIndex > 0) listState.scrollToItem(0)
        committedFilter = filterKey
        committedView = latestView
        if (categoryChanged) fade.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
    }
    val fadeLayer: Modifier = Modifier.graphicsLayer {
        val f = fade.value
        alpha = f
        translationY = (1f - f) * 10.dp.toPx()
    }
    val addedFlash = remember { com.bnbcemilan.app.ui.menu.AddedFlash() }

    fun handleAdd(productId: String) {
        val p = catalog.product(productId) ?: return
        val name = MenuRules.displayName(p)
        if (p.isSold) {
            showToast("$name belum tersedia")
            return
        }
        detailId = p.id
    }

    // Kolom cari duduk di tepi pita olive (HeaderBridge) dan ikut menggulir masuk ke belakang header
    // utama; chip kategori menempel (sticky) tepat di bawah header setelah kolom cari lewat.
    val menuTop: @Composable () -> Unit = {
        HeaderBridge {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                SearchField(
                    value = query,
                    onChange = {
                        query = it
                        if (it.isNotBlank()) category = MenuRules.ALL_CAT
                    },
                    onSearch = { focus.clearFocus() },
                    focusRequester = searchFocus,
                    modifier = Modifier.widthIn(max = 1200.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }
    val chipRow: @Composable () -> Unit = {
        ChipRow(chips, safeCategory, chipState, onSelect = { if (it != safeCategory) category = it })
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalAddedFlash provides addedFlash) {
    Box(modifier.fillMaxSize()) {
      Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val contentWidth = if (maxWidth > 1200.dp) 1200.dp else maxWidth
            val columns = gridColumns(contentWidth)
            when {
                state.products.isEmpty() && state.status == CatalogStatus.ERROR -> Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    menuTop()
                    chipRow()
                    ErrorState(
                        message = state.error ?: "Periksa koneksi internet lalu coba lagi.",
                        onRetry = onRetry,
                        retrying = state.refreshing,
                    )
                }
                state.products.isEmpty() && state.status == CatalogStatus.LOADING ->
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                        menuTop()
                        chipRow()
                        Box(Modifier.weight(1f).fillMaxWidth().widthIn(max = 1200.dp)) { MenuGridSkeleton(columns) }
                    }
                else -> LazyColumn(
                    state = listState,
                    flingBehavior = com.bnbcemilan.app.ui.components.rememberLenisFling(),
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(top = 0.dp, bottom = bottomSpace + 16.dp),
                ) {
                    item(key = "top") { menuTop() }
                    stickyHeader(key = "chips") { chipRow() }
                    when (val v = shownView) {
                        is MenuView.Empty -> item(key = "empty") {
                            EmptyBox(v, Modifier.widthIn(max = 1200.dp).fillMaxWidth().padding(horizontal = 16.dp).then(fadeLayer))
                        }
                        is MenuView.Sections -> v.sections.forEach { section ->
                            sectionItems(
                                section, columns,
                                onOpen = { detailId = it }, onAdd = { handleAdd(it) },
                                fadeLayer = fadeLayer,
                                stagger = !hasSwitched,
                            )
                        }
                    }
                }
            }
        }
      }

    val showTop by remember { derivedStateOf { listState.firstVisibleItemIndex >= 3 } }
    ScrollToTopButton(
        visible = showTop,
        onClick = { scope.launch { listState.animateScrollToItem(0) } },
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomSpace + 8.dp),
    )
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
                        if (added > 0) {
                            // Tunggu lembar detail turun sebentar supaya perubahan + → ✓ terlihat di kartunya.
                            delay(220)
                            addedFlash.flash(p.id)
                        }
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
    fadeLayer: Modifier = Modifier,
    stagger: Boolean = true,
) {
    val wrap = Modifier.widthIn(max = 1200.dp).fillMaxWidth().padding(horizontal = 16.dp)
    item(key = "h:${section.id}") {
        Row(
            wrap.then(fadeLayer).padding(bottom = if (section.subtitle != null) 4.dp else 12.dp).semantics { heading() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                BnbIcons.forCategory(section.id, section.title, section.isBestSeller),
                contentDescription = null,
                tint = if (section.isBestSeller) BnbColors.Orange else BnbColors.OliveDeep,
                modifier = Modifier.size(26.dp),
            )
            Text(
                section.title,
                fontSize = 22.sp, fontWeight = FontWeight.Bold,
                color = BnbColors.Dark,
            )
        }
    }
    section.subtitle?.let { sub ->
        item(key = "s:${section.id}") {
            Text(sub, fontSize = 13.sp, color = BnbColors.Muted, modifier = wrap.then(fadeLayer).padding(bottom = 12.dp))
        }
    }
    if (section.isBestSeller && section.products.isEmpty()) {
        item(key = "bsempty") { BestSellerEmpty(wrap.then(fadeLayer)) }
    } else {
        val rows = section.products.chunked(columns)
        rows.forEachIndexed { ri, row ->
            item(key = "r:${section.id}:$ri:${row.joinToString(",") { it.id }}") {
                ProductRow(
                    row, columns, onOpen, onAdd,
                    wrap.then(fadeLayer).padding(bottom = 12.dp).let { if (stagger) it.staggerIn(ri) else it },
                )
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
    onOpen: (String) -> Unit,
    onAdd: (String) -> Unit,
    modifier: Modifier,
) {
    // Baris yang punya kartu Best Seller diberi ruang di atas untuk badge yang menjorok.
    val badgeRoom = if (row.any { (it.bestSeller ?: 0) > 0 }) 12.dp else 0.dp
    Row(modifier.padding(top = badgeRoom).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        row.forEach { p ->
            ProductCard(
                product = p,
                onOpen = { onOpen(p.id) },
                onAdd = { onAdd(p.id) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                compact = true,
            )
        }
        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun SearchField(
    value: String,
    onChange: (String) -> Unit,
    onSearch: () -> Unit,
    focusRequester: androidx.compose.ui.focus.FocusRequester,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(BnbColors.White, shape)
            .border(1.5.dp, BnbColors.Line, shape)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(BnbIcons.Search, contentDescription = null, tint = BnbColors.Muted, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text("Cari makanan favoritmu...", fontSize = 15.sp, color = BnbColors.Muted, maxLines = 1)
            BasicTextField(
                value = value,
                onValueChange = { onChange(it.take(60)) },
                singleLine = true,
                textStyle = TextStyle(fontFamily = com.bnbcemilan.app.ui.theme.BnbFontFamily, fontSize = 15.sp, color = BnbColors.Dark),
                cursorBrush = SolidColor(BnbColors.Orange),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).semantics { contentDescription = "Cari makanan" },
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

/**
 * Baris chip: "Semua Menu" terkunci di pojok kiri (tidak ikut menggulir). Saat chip lain digeser ke kiri,
 * teksnya memudar perlahan (parallax: bergeser lebih lambat dari gulir) dan border menyusut sampai
 * pas mengelilingi ikon saja. Lebar chip menyusut searah gulir 1:1, jadi jarak ke chip berikutnya tetap.
 */
@Composable
private fun ChipRow(
    chips: List<MenuChip>,
    active: String,
    chipState: androidx.compose.foundation.lazy.LazyListState,
    onSelect: (String) -> Unit,
) {
    val all = chips.firstOrNull { it.id == MenuRules.ALL_CAT }
    val rest = remember(chips) { chips.filter { it.id != MenuRules.ALL_CAT } }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = androidx.compose.material3.LocalTextStyle.current.merge(TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold))
    val minW = 42.dp
    // ikon (13) + ikon (16) + jarak (6) + teks + padding kanan (14)
    val fullW = with(density) { (measurer.measure(all?.name ?: "", style).size.width).toDp() } + 49.dp
    val deltaPx = with(density) { (fullW - minW).toPx() }.coerceAtLeast(1f)
    val progress by remember(deltaPx) {
        derivedStateOf {
            if (chipState.firstVisibleItemIndex > 0) 1f
            else (chipState.firstVisibleItemScrollOffset / deltaPx).coerceIn(0f, 1f)
        }
    }

    // Pilih kategori selain "Semua Menu" (dari chip atau dari Beranda): chip "Semua Menu" mengecil jadi ikon
    // dan chip terpilih diletakkan tepat di sampingnya. Untuk chip di ujung kanan gulir mentok lebih dulu
    // (dibatasi Compose), jadi chip tetap tampak penuh walau tak bisa sampai ke samping ikon.
    LaunchedEffect(active, rest, deltaPx) {
        if (active == MenuRules.ALL_CAT) { chipState.animateScrollToItem(0); return@LaunchedEffect }
        val idx = rest.indexOfFirst { it.id == active }
        if (idx < 0) return@LaunchedEffect
        // Chip dari belakang: langsung ke pojok kanan baris (satu gerakan lurus, tanpa mampir ke samping ikon).
        // Hanya bila baris memang bisa digulir sejauh itu; chip paling depan (Best Seller, Serundeng) tidak
        // bisa, jadi tetap memakai perilaku lama: dirapatkan ke samping ikon.
        val viewportPx = chipState.layoutInfo.viewportSize.width.toFloat()
        if (viewportPx > 0f) {
            fun chipPx(c: MenuChip): Float =
                measurer.measure(c.name, style).size.width +
                    with(density) { (28.dp + if (c.isBestSeller) 22.dp else 0.dp).toPx() }
            val gap = with(density) { 8.dp.toPx() }
            val startPad = with(density) { (16.dp + fullW + 8.dp).toPx() }
            val endPad = with(density) { 16.dp.toPx() }
            val left = startPad + rest.take(idx).sumOf { (chipPx(it) + gap).toDouble() }.toFloat()
            val wanted = viewportPx - endPad - chipPx(rest[idx])
            val needScroll = left - wanted
            if (needScroll > 0f) {
                chipState.animateScrollToItem(0, scrollOffset = needScroll.roundToInt())
                return@LaunchedEffect
            }
        }
        chipState.animateScrollToItem(idx, scrollOffset = deltaPx.roundToInt())
    }

    // Fade tepi: hanya muncul kalau memang ada chip yang terpotong, supaya chip yang diam tidak ikut pudar.
    // Kiri: tumbuh pelan setelah chip mulai meluncur ke belakang chip terkunci. Kanan: ada selama masih bisa digulir.
    val fadeLeftPx = with(density) { 20.dp.toPx() }
    val fadeRightPx = with(density) { 24.dp.toPx() }
    val leftStrength by remember(deltaPx, fadeLeftPx) {
        derivedStateOf {
            if (chipState.firstVisibleItemIndex > 0) 1f
            else ((chipState.firstVisibleItemScrollOffset - deltaPx) / fadeLeftPx).coerceIn(0f, 1f)
        }
    }
    val rightStrength by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (chipState.canScrollForward) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(160),
        label = "chipFadeRight",
    )

    Box(Modifier.fillMaxWidth().background(BnbColors.Cream), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = 1200.dp).fillMaxWidth()) {
            LazyRow(
                state = chipState,
                flingBehavior = com.bnbcemilan.app.ui.components.rememberLenisFling(),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        // Tepi kiri: chip yang meluncur ke belakang chip terkunci memudar halus (kurva lembut),
                        // dan baru muncul setelah benar-benar ada chip yang tertutup.
                        if (all != null && leftStrength > 0.01f) {
                            val pinned = (16.dp + androidx.compose.ui.unit.lerp(fullW, minW, progress) + 8.dp).toPx()
                            val end = pinned + fadeLeftPx * leftStrength
                            val p = pinned / end
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0f to Color.Transparent,
                                    p to Color.Transparent,
                                    (p + (1f - p) * 0.35f) to Color.Black.copy(alpha = 0.2f),
                                    (p + (1f - p) * 0.70f) to Color.Black.copy(alpha = 0.65f),
                                    1f to Color.Black,
                                    startX = 0f, endX = end,
                                ),
                                size = androidx.compose.ui.geometry.Size(end, size.height),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                        // Tepi kanan: penanda masih ada chip lain di sebelah kanan, simetris dengan kiri.
                        if (rightStrength > 0.01f) {
                            val w = fadeRightPx * rightStrength
                            val x0 = size.width - w
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0f to Color.Black,
                                    0.30f to Color.Black.copy(alpha = 0.65f),
                                    0.65f to Color.Black.copy(alpha = 0.2f),
                                    1f to Color.Transparent,
                                    startX = x0, endX = size.width,
                                ),
                                topLeft = androidx.compose.ui.geometry.Offset(x0, 0f),
                                size = androidx.compose.ui.geometry.Size(w, size.height),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    },
                contentPadding = PaddingValues(
                    start = if (all != null) 16.dp + fullW + 8.dp else 16.dp,
                    end = 16.dp, top = 6.dp, bottom = 10.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(rest, key = { _, c -> c.id }) { _, c ->
                    CategoryChip(c, active = c.id == active, onClick = { onSelect(c.id) })
                }
            }
            if (all != null) {
                // Alas krem menutupi chip lain yang meluncur di belakang chip terkunci.
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .background(BnbColors.Cream)
                        .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 10.dp),
                ) {
                    val p = progress
                    PinnedAllChip(
                        chip = all,
                        active = all.id == active,
                        width = androidx.compose.ui.unit.lerp(fullW, minW, p),
                        progress = p,
                        onClick = { onSelect(all.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PinnedAllChip(chip: MenuChip, active: Boolean, width: Dp, progress: Float, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    val spec = androidx.compose.animation.core.tween<androidx.compose.ui.graphics.Color>(220)
    val bg = androidx.compose.animation.animateColorAsState(if (active) BnbColors.OliveDeep else BnbColors.White, spec, label = "pinBg").value
    val fg = androidx.compose.animation.animateColorAsState(if (active) BnbColors.White else BnbColors.Dark, spec, label = "pinFg").value
    val line = androidx.compose.animation.animateColorAsState(if (active) BnbColors.OliveDeep else BnbColors.Line, spec, label = "pinLine").value
    val iconTint = androidx.compose.animation.animateColorAsState(if (active) BnbColors.White else BnbColors.OliveDeep, spec, label = "pinIcon").value
    Box(
        Modifier
            .width(width)
            .height(42.dp)
            .pressScale(0.95f)
            .background(bg, shape)
            .border(1.5.dp, line, shape)
            .clip(shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = active; contentDescription = chip.name },
    ) {
        Icon(
            BnbIcons.Grid, contentDescription = null, tint = iconTint,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 13.dp).size(16.dp),
        )
        Text(
            chip.name, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .graphicsLayer {
                    // Parallax: teks bergeser ke kiri lebih lambat dari gulir sambil memudar lebih dulu.
                    translationX = -progress * 14.dp.toPx()
                    alpha = (1f - progress * 1.7f).coerceIn(0f, 1f)
                }
                .padding(start = 35.dp)
                .wrapContentWidth(Alignment.Start, unbounded = true),
        )
    }
}

@Composable
private fun CategoryChip(chip: MenuChip, active: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    val bg = androidx.compose.animation.animateColorAsState(if (active) BnbColors.OliveDeep else BnbColors.White, androidx.compose.animation.core.tween(220), label = "chipBg").value
    val fg = androidx.compose.animation.animateColorAsState(if (active) BnbColors.White else BnbColors.Dark, androidx.compose.animation.core.tween(220), label = "chipFg").value
    val line = androidx.compose.animation.animateColorAsState(if (active) BnbColors.OliveDeep else BnbColors.Line, androidx.compose.animation.core.tween(220), label = "chipLine").value
    Row(
        Modifier
            .defaultMinSize(minHeight = 42.dp)
            .pressScale(0.95f)
            .background(bg, shape)
            .border(1.5.dp, line, shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = active }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (chip.isBestSeller) {
            Icon(BnbIcons.Flame, contentDescription = null, tint = androidx.compose.animation.animateColorAsState(if (active) BnbColors.White else BnbColors.Orange, androidx.compose.animation.core.tween(220), label = "chipIcon").value, modifier = Modifier.size(16.dp))
        }
        if (chip.id == MenuRules.ALL_CAT) {
            Icon(BnbIcons.Grid, contentDescription = null, tint = androidx.compose.animation.animateColorAsState(if (active) BnbColors.White else BnbColors.OliveDeep, androidx.compose.animation.core.tween(220), label = "chipAllIcon").value, modifier = Modifier.size(16.dp))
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
internal fun BestSellerEmpty(modifier: Modifier = Modifier) {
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
