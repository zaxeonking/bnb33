package com.bnbcemilan.app.ui.home


import com.bnbcemilan.app.ui.components.pressScale

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.zIndex
import com.bnbcemilan.app.ui.components.HeaderBridge
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.R
import com.bnbcemilan.app.core.StoreConfig
import com.bnbcemilan.app.ui.components.Links
import com.bnbcemilan.app.ui.components.rememberReducedMotion
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors
import java.time.LocalDate
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import com.bnbcemilan.app.data.api.ProductReview
import com.bnbcemilan.app.data.repo.CatalogState
import com.bnbcemilan.app.data.repo.CatalogStatus
import com.bnbcemilan.app.domain.MenuRules
import com.bnbcemilan.app.domain.MenuSection
import com.bnbcemilan.app.domain.MenuView
import com.bnbcemilan.app.domain.model.Category
import com.bnbcemilan.app.ui.components.ErrorState
import com.bnbcemilan.app.ui.components.HomeSectionsSkeleton
import com.bnbcemilan.app.ui.menu.BestSellerEmpty
import com.bnbcemilan.app.ui.menu.ProductCard
import com.bnbcemilan.app.ui.menu.ProductSheet
import com.bnbcemilan.app.ui.menu.addMany
import com.bnbcemilan.app.ui.menu.addedToast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.bnbcemilan.app.ui.menu.LocalAddedFlash
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter

/**
 * Beranda: chip kategori dan baris menu geser per kategori (maks. 4 + tombol lihat semua).
 * [bottomSpace] = ruang untuk tab bar agar kartu terbawah tidak tertutup.
 */
@Composable
fun HomeScreen(
    state: CatalogState,
    onRetry: () -> Unit,
    addToCart: suspend (productId: String, optionId: String?) -> Boolean,
    loadReviews: suspend (String) -> List<ProductReview>,
    showToast: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenSearch: () -> Unit,
    bottomSpace: Dp,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val catalog = remember(state.products) { state.catalog }

    var category by rememberSaveable { mutableStateOf(MenuRules.ALL_CAT) }
    val safeCategory = MenuRules.validCategory(category, state.categories, state.bestSellerReady)
    LaunchedEffect(safeCategory) { if (category != safeCategory) category = safeCategory }

    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }

    val view = remember(state.products, state.categories, safeCategory, query, state.bestSellerFill) {
        MenuRules.view(state.products, state.categories, safeCategory, query, state.bestSellerFill)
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

    val homeScroll = rememberScrollState()
    com.bnbcemilan.app.ui.components.ResetOnTabLeave { homeScroll.scrollTo(0) }
    androidx.compose.runtime.CompositionLocalProvider(LocalAddedFlash provides addedFlash) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(homeScroll, flingBehavior = com.bnbcemilan.app.ui.components.rememberLenisFling()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HomeMenu(
            scroll = homeScroll,
            state = state,
            view = view,
            query = query,
            onQuery = { query = it },
            selected = safeCategory,
            onSelect = { category = it },
            onRetry = onRetry,
            onOpenMenu = onOpenMenu,
            onOpenCategory = onOpenCategory,
            onOpenSearch = onOpenSearch,
            onOpenProduct = { detailId = it },
            onAdd = { handleAdd(it) },
        )
        // Ruang untuk tab bar agar kartu terbawah tidak tertutup.
        Spacer(Modifier.height(bottomSpace + 16.dp))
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

// ------------------------------------------------------------------ Menu di beranda

private const val HOME_MAX_ITEMS = 4

/** Lebar kartu Beranda = lebar kartu grid di tab Menu (kolom & jarak sama), supaya keduanya identik. */
@Composable
private fun homeCardWidth(): androidx.compose.ui.unit.Dp {
    val screen = LocalConfiguration.current.screenWidthDp.dp
    val content = if (screen > 1200.dp) 1200.dp else screen
    val columns = com.bnbcemilan.app.ui.menu.gridColumns(content)
    return (content - 32.dp - 12.dp * (columns - 1)) / columns
}
// Dipakai skeleton saja; tinggi kartu asli dihitung dari isi (lihat HomeSection) supaya tidak ada ruang kosong.
private val HomeCardHeight = 172.dp

private enum class HomePhase { LOADING, ERROR, READY }
private data class HomeContent(val phase: HomePhase, val category: String, val view: MenuView)

@Composable
private fun HomeMenu(
    scroll: androidx.compose.foundation.ScrollState,
    state: CatalogState,
    view: MenuView,
    query: String,
    onQuery: (String) -> Unit,
    selected: String,
    onSelect: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onAdd: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth().widthIn(max = 1200.dp)) {
        // Pita olive bersambung dengan header utama; kolom cari di tepinya, ikut menggulir ke belakang header.
        HeaderBridge {
            HomeSearch(
                onClick = onOpenSearch,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        // Chip kategori menempel di bawah header setelah kolom cari lewat (sticky lewat translationY).
        var chipsTop by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        HomeChips(
            bestSellerReady = state.bestSellerReady,
            selected = selected,
            onSelect = onSelect,
            onOpenMenu = onOpenMenu,
            modifier = Modifier
                .zIndex(1f)
                .onPlaced { chipsTop = it.positionInParent().y }
                .graphicsLayer { translationY = (scroll.value - chipsTop).coerceAtLeast(0f) }
                .background(BnbColors.Cream),
        )
        HomeBanner(
            onOrder = onOpenMenu,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            scrollY = { scroll.value.toFloat() },
        )
        // Ganti kategori (Semua <-> Best Seller) atau skeleton -> isi: memudar silang, tinggi menyesuaikan halus.
        val phase = when {
            state.products.isEmpty() && state.status == CatalogStatus.ERROR -> HomePhase.ERROR
            state.products.isEmpty() -> HomePhase.LOADING
            else -> HomePhase.READY
        }
        androidx.compose.animation.AnimatedContent(
            targetState = HomeContent(phase, selected, view),
            contentKey = { it.phase to it.category },
            transitionSpec = {
                // Tanpa tumpang tindih: isi lama hilang dulu (110 ms), baru isi baru muncul (judul + kartu sekaligus,
                // satu lapisan). Crossfade lama membuat dua judul bertumpuk di posisi yang sama (teks "hantu").
                (androidx.compose.animation.fadeIn(
                    androidx.compose.animation.core.tween(190, delayMillis = 110, easing = androidx.compose.animation.core.LinearOutSlowInEasing),
                ) togetherWith
                    androidx.compose.animation.fadeOut(
                        androidx.compose.animation.core.tween(110, easing = androidx.compose.animation.core.FastOutLinearInEasing),
                    )) using
                    androidx.compose.animation.SizeTransform(clip = false) { _, _ ->
                        androidx.compose.animation.core.tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                    }
            },
            label = "homeContent",
        ) { c ->
            val v = c.view
            Column(Modifier.fillMaxWidth()) {
            when {
                c.phase == HomePhase.ERROR -> ErrorState(
                    message = state.error ?: "Periksa koneksi internet lalu coba lagi.",
                    onRetry = onRetry,
                    retrying = state.refreshing,
                )
                c.phase == HomePhase.LOADING -> HomeSectionsSkeleton(homeCardWidth(), HomeCardHeight)
                v is MenuView.Empty -> Column(
                    Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(v.title, color = BnbColors.Dark, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    if (v.text.isNotEmpty()) {
                        Text(v.text, color = BnbColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                }
                v is MenuView.Sections -> v.sections.forEach { section ->
                    if (section.isBestSeller && section.products.isEmpty()) {
                        HomeBestSellerEmpty(section)
                    } else if (section.products.isNotEmpty()) {
                        HomeSection(section, if (query.isBlank()) HOME_MAX_ITEMS else Int.MAX_VALUE, { onOpenCategory(section.id) }, onOpenProduct, onAdd, scroll)
                    }
                }
            }
            }
        }
    }
}

/** Kolom cari di Beranda hanya pintu: ketuk langsung membuka tab Menu dengan kolom cari aktif. */
@Composable
private fun HomeSearch(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(BnbColors.White, shape)
            .border(1.5.dp, BnbColors.Line, shape)
            .clip(shape)
            .clickable(role = Role.Button, onClickLabel = "Buka pencarian menu", onClick = onClick)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(BnbIcons.Search, contentDescription = null, tint = BnbColors.Muted, modifier = Modifier.size(20.dp))
        Text("Cari makanan favoritmu...", fontSize = 15.sp, color = BnbColors.Muted, maxLines = 1)
    }
}

/** Hanya 3 kotak: "Semua" dan "Best Seller" membagi lebar sama rata, lalu tombol bulat ke tab Menu. */
@Composable
private fun HomeChips(
    bestSellerReady: Boolean,
    selected: String,
    onSelect: (String) -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HomeChip(
            "Semua",
            active = selected == MenuRules.ALL_CAT,
            icon = BnbIcons.Menu,
            inactiveIconTint = BnbColors.OliveDeep,
            onClick = { onSelect(MenuRules.ALL_CAT) },
            // Lebar sama rata dengan Best Seller (FitText mengecilkan teks bila sempit). Sendirian: mengisi lebar.
            modifier = Modifier.weight(1f),
        )
        if (bestSellerReady) {
            HomeChip(
                "Best Seller",
                active = selected == MenuRules.BS_CAT,
                icon = BnbIcons.Flame,
                inactiveIconTint = BnbColors.Orange,
                onClick = { onSelect(MenuRules.BS_CAT) },
                modifier = Modifier.weight(1f),
            )
        }
        // Hanya ikon, tanpa teks: langsung ke tab Menu.
        val shape = CircleShape
        Box(
            Modifier
                .size(42.dp)
                .background(BnbColors.White, shape)
                .border(1.5.dp, BnbColors.Line, shape)
                .clickable(role = Role.Button, onClick = onOpenMenu)
                .semantics { contentDescription = "Buka semua menu" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(BnbIcons.Grid, contentDescription = null, tint = BnbColors.OliveDeep, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun HomeChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    inactiveIconTint: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(999.dp)
    val bg = androidx.compose.animation.animateColorAsState(if (active) BnbColors.OliveDeep else BnbColors.White, androidx.compose.animation.core.tween(220), label = "chipBg").value
    val fg = androidx.compose.animation.animateColorAsState(if (active) BnbColors.White else BnbColors.Dark, androidx.compose.animation.core.tween(220), label = "chipFg").value
    val line = androidx.compose.animation.animateColorAsState(if (active) BnbColors.OliveDeep else BnbColors.Line, androidx.compose.animation.core.tween(220), label = "chipLine").value
    Row(
        modifier
            .defaultMinSize(minHeight = 42.dp)
            .pressScale(0.95f)
            .background(bg, shape)
            .border(1.5.dp, line, shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = active }
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        Icon(icon, contentDescription = null, tint = androidx.compose.animation.animateColorAsState(if (active) BnbColors.White else inactiveIconTint, androidx.compose.animation.core.tween(220), label = "chipIcon").value, modifier = Modifier.size(16.dp))
        com.bnbcemilan.app.ui.components.FitText(
            label, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

private const val ROW_IDLE_RESET_MS = 5_000L

/** Kategori yang petunjuk gesernya sudah diputar (selama proses aplikasi hidup). */
private val HintedSections = mutableSetOf<String>()

/** Best Seller belum ada isinya: judul tetap tampil + kotak penjelasan, sama dengan tab Menu. */
@Composable
private fun HomeBestSellerEmpty(section: MenuSection) {
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Row(
            Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp).semantics { heading() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(BnbIcons.Flame, contentDescription = null, tint = BnbColors.Orange, modifier = Modifier.size(26.dp))
            Text(section.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark)
        }
        BestSellerEmpty(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
    }
}

/** Satu kategori: judul + baris geser (maks. 4 menu) + tombol bulat ">" di ujung kanan. */
@Composable
private fun HomeSection(
    section: MenuSection,
    maxItems: Int,
    onOpenMenu: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onAdd: (String) -> Unit,
    parentScroll: androidx.compose.foundation.ScrollState,
) {
    val cardWidth = homeCardWidth()
    // Badge Best Seller menjorok ke atas kartu: beri jarak ekstra di bawah judul section supaya tidak menabrak.
    val hasBadge = section.products.take(maxItems).any { (it.bestSeller ?: 0) > 0 }
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Row(
            Modifier.padding(horizontal = 16.dp).padding(bottom = if (hasBadge) 26.dp else 12.dp).semantics { heading() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                BnbIcons.forCategory(section.id, section.title, section.isBestSeller),
                contentDescription = null,
                tint = if (section.isBestSeller) BnbColors.Orange else BnbColors.OliveDeep,
                modifier = Modifier.size(26.dp),
            )
            Text(section.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark)
        }
        // Baris menu yang digeser kembali ke awal bila 5 detik tak disentuh; ganti tab = langsung ke awal.
        val rowScroll = androidx.compose.foundation.rememberScrollState()
        // Pantau lewat snapshotFlow dan abaikan perubahan selama animasi otomatis berjalan (animasinya sendiri
        // membuat isScrollInProgress = true; kalau dipantau langsung, efeknya akan membatalkan animasi).
        LaunchedEffect(rowScroll) {
            var autoResetting = false
            androidx.compose.runtime.snapshotFlow { rowScroll.isScrollInProgress to (rowScroll.value > 0) }
                .filter { !autoResetting }
                .collectLatest { (scrolling, away) ->
                    if (!scrolling && away) {
                        kotlinx.coroutines.delay(ROW_IDLE_RESET_MS)
                        autoResetting = true
                        try {
                            rowScroll.animateScrollTo(0)
                        } finally {
                            autoResetting = false
                        }
                    }
                }
        }
        com.bnbcemilan.app.ui.components.ResetOnTabLeave { rowScroll.scrollTo(0) }

        // Petunjuk "bisa digeser": begitu baris ini masuk layar (saat halaman digulir), baris bergeser sedikit ke kiri
        // lalu kembali. Sekali per kategori selama aplikasi hidup; dibatalkan otomatis bila pelanggan menyentuhnya.
        val reducedMotion = rememberReducedMotion()
        val screenHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
        val hintPx = with(androidx.compose.ui.platform.LocalDensity.current) { 56.dp.toPx() }.toInt()
        var inView by remember { mutableStateOf(false) }
        LaunchedEffect(inView, section.id) {
            if (!inView || reducedMotion || section.id in HintedSections || section.products.size < 2) return@LaunchedEffect
            delay(450)   // tunggu transisi ganti kategori / gulir mereda
            if (rowScroll.value != 0 || rowScroll.isScrollInProgress || section.id in HintedSections) return@LaunchedEffect
            HintedSections.add(section.id)
            rowScroll.animateScrollTo(hintPx, androidx.compose.animation.core.tween(340, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            rowScroll.animateScrollTo(0, androidx.compose.animation.core.tween(460, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        }
        val stopScope = rememberCoroutineScope()
        // Tinggi baris = kartu tertinggi (dihitung dari isi, seperti baris grid di tab Menu), bukan perkiraan:
        // tidak ada lagi baris rating/terjual yang terpotong di HP dengan ukuran teks berbeda.
        Row(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { c ->
                    val b = c.boundsInWindow()
                    // Terlihat di area tengah layar (di atas tab bar), bukan sekadar menyentuh tepinya.
                    inView = b.top < screenHeightPx * 0.72f && b.bottom > screenHeightPx * 0.28f
                }
                // Gulir halaman yang masih meluncur dihentikan begitu jari menyentuh baris ini, supaya geser
                // samping langsung bisa tanpa menunggu luncuran berhenti sendiri.
                .pointerInput(parentScroll) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        if (parentScroll.isScrollInProgress) {
                            stopScope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                parentScroll.stopScroll(androidx.compose.foundation.MutatePriority.UserInput)
                            }
                        }
                    }
                }
                .horizontalScroll(rowScroll, flingBehavior = com.bnbcemilan.app.ui.components.rememberLenisFling())
                .padding(horizontal = 16.dp)
                .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            section.products.take(maxItems).forEach { p ->
                androidx.compose.runtime.key(p.id) {
                    ProductCard(
                        product = p,
                        onOpen = { onOpenProduct(p.id) },
                        onAdd = { onAdd(p.id) },
                        // Tanpa staggerIn: muncul bersama judul lewat transisi AnimatedContent (staggerIn membuat kartu telat dari judul
                        // dan memotong badge BEST SELLER yang menjorok keluar selama alpha < 1).
                        modifier = Modifier.width(cardWidth).fillMaxHeight(),
                        compact = true,
                    )
                }
            }
            Box(Modifier.fillMaxHeight().padding(end = 4.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(48.dp)
                        .background(BnbColors.Orange, CircleShape)
                        .clickable(role = Role.Button, onClick = onOpenMenu)
                        .semantics { contentDescription = "Lihat semua ${section.title}" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(BnbIcons.Chevron, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}
