package com.bnbcemilan.app.ui.home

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
import androidx.compose.foundation.layout.Column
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
import com.bnbcemilan.app.domain.VariantPick
import com.bnbcemilan.app.domain.model.Category
import com.bnbcemilan.app.ui.components.ErrorState
import com.bnbcemilan.app.ui.components.LoadingState
import com.bnbcemilan.app.ui.menu.ProductCard
import com.bnbcemilan.app.ui.menu.ProductSheet
import com.bnbcemilan.app.ui.menu.VariantSheet
import kotlinx.coroutines.launch

/** Tiga panel di Beranda (satu tampil sekali waktu). Nama dipakai untuk menyimpan state. */
enum class HomePanel { KONTAK, CARA, SOSIAL }

private const val ADMIN_EMAIL = "anrasyauqiybahij@gmail.com"
private const val ADMIN_NAME = "Anra Syauqiy Bahij"
private const val IG_URL = "https://www.instagram.com/anra_bahij?jplx=aXIzdW13NW14dnli"
private const val TIKTOK_URL = "https://www.tiktok.com/@anrabahij"

/**
 * Beranda: chip kategori, baris menu geser per kategori (maks. 4 + tombol lihat semua),
 * tiga tombol (Kontak / Cara Pesan / Sosial), panel isi, footer.
 * [bottomSpace] = ruang untuk tab bar agar footer tidak tertutup.
 */
@Composable
fun HomeScreen(
    state: CatalogState,
    onRetry: () -> Unit,
    addToCart: suspend (productId: String, optionId: String?) -> Boolean,
    loadReviews: suspend (String) -> List<ProductReview>,
    showToast: (String) -> Unit,
    onOpenMenu: () -> Unit,
    bottomSpace: Dp,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val catalog = remember(state.products) { state.catalog }

    var panelName by rememberSaveable { mutableStateOf<String?>(null) }
    val panel: HomePanel? = panelName?.let { n -> HomePanel.entries.firstOrNull { it.name == n } }

    var category by rememberSaveable { mutableStateOf(MenuRules.ALL_CAT) }
    val safeCategory = MenuRules.validCategory(category, state.categories, state.bestSellerReady)
    LaunchedEffect(safeCategory) { if (category != safeCategory) category = safeCategory }

    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var variantId by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }

    val view = remember(state.products, state.categories, safeCategory, query, state.bestSellerFill) {
        MenuRules.view(state.products, state.categories, safeCategory, query, state.bestSellerFill)
    }

    fun handleAdd(productId: String) {
        val p = catalog.product(productId) ?: return
        val name = MenuRules.displayName(p)
        if (p.isSold) {
            showToast("$name belum tersedia")
            return
        }
        if (p.variantGroups.isNotEmpty()) {
            detailId = null
            variantId = p.id
            return
        }
        detailId = null
        scope.launch {
            showToast(if (addToCart(p.id, null)) "$name ditambahkan ✓" else "Keranjang sudah penuh")
        }
    }

    // Dari panel, Kembali menutup panel lebih dulu (kembali ke tiga tombol).
    BackHandler(enabled = panel != null) { panelName = null }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = panel,
            transitionSpec = {
                (fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 40 }) togetherWith fadeOut(tween(120))
            },
            label = "homePanel",
            modifier = Modifier.fillMaxWidth(),
        ) { shown ->
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (shown == null) {
                    HomeMenu(
                        state = state,
                        view = view,
                        query = query,
                        onQuery = { query = it },
                        selected = safeCategory,
                        onSelect = { category = it },
                        onRetry = onRetry,
                        onOpenMenu = onOpenMenu,
                        onOpenProduct = { detailId = it },
                        onAdd = { handleAdd(it) },
                    )
                    Hub(onOpen = { panelName = it.name })
                } else {
                    PanelBackButton { panelName = null }
                    when (shown) {
                        HomePanel.KONTAK -> ContactPanel()
                        HomePanel.CARA -> HowPanel()
                        HomePanel.SOSIAL -> SocialPanel()
                    }
                }
            }
        }

        HomeFooter(bottomSpace)
    }

    detailId?.let { id ->
        val p = catalog.product(id)
        if (p == null) {
            LaunchedEffect(id) { detailId = null }
        } else {
            ProductSheet(
                product = p,
                loadReviews = loadReviews,
                onAdd = { handleAdd(p.id) },
                onDismiss = { detailId = null },
            )
        }
    }

    variantId?.let { id ->
        val p = catalog.product(id)
        if (p == null || p.isSold || p.variantGroups.isEmpty()) {
            LaunchedEffect(id) { variantId = null }
        } else {
            VariantSheet(
                product = p,
                catalog = catalog,
                onConfirm = { optionId ->
                    scope.launch {
                        val ok = addToCart(p.id, optionId)
                        variantId = null
                        showToast(if (ok) VariantPick.addedText(catalog, p, optionId) else "Keranjang sudah penuh")
                    }
                },
                onDismiss = { variantId = null },
            )
        }
    }
}

// ------------------------------------------------------------------ Menu di beranda

private const val HOME_MAX_ITEMS = 4
private val HomeCardWidth = 172.dp
private val HomeCardHeight = 226.dp

@Composable
private fun HomeMenu(
    state: CatalogState,
    view: MenuView,
    query: String,
    onQuery: (String) -> Unit,
    selected: String,
    onSelect: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onAdd: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth().widthIn(max = 1200.dp).padding(top = 4.dp)) {
        HomeSearch(
            value = query,
            onChange = onQuery,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
        HomeChips(
            categories = state.categories,
            bestSellerReady = state.bestSellerReady,
            selected = selected,
            onSelect = onSelect,
            onOpenMenu = onOpenMenu,
        )
        HomeBanner(
            onOrder = onOpenMenu,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
        when {
            state.products.isEmpty() && state.status == CatalogStatus.ERROR -> ErrorState(
                message = state.error ?: "Periksa koneksi internet lalu coba lagi.",
                onRetry = onRetry,
                retrying = state.refreshing,
            )
            state.products.isEmpty() -> LoadingState("Memuat menu…")
            view is MenuView.Empty -> Column(
                Modifier.fillMaxWidth().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(view.title, color = BnbColors.Dark, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                if (view.text.isNotEmpty()) {
                    Text(view.text, color = BnbColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            }
            view is MenuView.Sections -> view.sections.forEach { section ->
                if (section.products.isNotEmpty()) {
                    HomeSection(section, if (query.isBlank()) HOME_MAX_ITEMS else Int.MAX_VALUE, onOpenMenu, onOpenProduct, onAdd)
                }
            }
        }
    }
}

@Composable
private fun HomeSearch(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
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
                textStyle = TextStyle(fontSize = 15.sp, color = BnbColors.Dark),
                cursorBrush = SolidColor(BnbColors.Orange),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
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
private fun HomeChips(
    categories: List<Category>,
    bestSellerReady: Boolean,
    selected: String,
    onSelect: (String) -> Unit,
    onOpenMenu: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = MenuRules.ALL_CAT) {
            HomeChip("Semua", active = selected == MenuRules.ALL_CAT, onClick = { onSelect(MenuRules.ALL_CAT) })
        }
        if (bestSellerReady) {
            item(key = MenuRules.BS_CAT) {
                HomeChip(
                    "Best Seller",
                    active = selected == MenuRules.BS_CAT,
                    icon = BnbIcons.Flame,
                    onClick = { onSelect(MenuRules.BS_CAT) },
                )
            }
        }
        items(categories, key = { it.id }) { c ->
            HomeChip(c.name, active = selected == c.id, onClick = { onSelect(c.id) })
        }
        item(key = "open-menu") {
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
}

@Composable
private fun HomeChip(label: String, active: Boolean, onClick: () -> Unit, icon: ImageVector? = null) {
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
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (active) BnbColors.White else BnbColors.Orange, modifier = Modifier.size(16.dp))
        }
        Text(label, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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
) {
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Text(
            section.title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = BnbColors.Dark,
            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 10.dp).semantics { heading() },
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(section.products.take(maxItems), key = { it.id }) { p ->
                ProductCard(
                    product = p,
                    onOpen = { onOpenProduct(p.id) },
                    onAdd = { onAdd(p.id) },
                    modifier = Modifier.width(HomeCardWidth).height(HomeCardHeight),
                )
            }
            item(key = "more:${section.id}") {
                Box(Modifier.height(HomeCardHeight).padding(end = 4.dp), contentAlignment = Alignment.Center) {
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
}

// ------------------------------------------------------------------ Tiga tombol

private data class HubItem(
    val panel: HomePanel,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
)

private val HubItems = listOf(
    HubItem(HomePanel.KONTAK, "Kontak Admin", "WhatsApp & Email", BnbIcons.ChatContact, BnbColors.Olive),
    HubItem(HomePanel.CARA, "Cara Pesan", "4 langkah mudah", BnbIcons.Phone, BnbColors.Orange),
    HubItem(HomePanel.SOSIAL, "Sosial Media", "Instagram & TikTok", BnbIcons.Globe, BnbColors.Brown),
)

@Composable
private fun Hub(onOpen: (HomePanel) -> Unit) {
    val wide = LocalConfiguration.current.screenWidthDp >= 960
    if (wide) {
        Row(
            Modifier.wrapWidth().padding(top = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HubItems.forEach { HubButton(it, { onOpen(it.panel) }, Modifier.weight(1f)) }
        }
    } else {
        Column(
            Modifier.wrapWidth(600.dp).padding(top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HubItems.forEach { HubButton(it, { onOpen(it.panel) }, Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
private fun HubButton(item: HubItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .shadow(3.dp, shape, ambientColor = Color(0x1A2D2D2D), spotColor = Color(0x1A2D2D2D))
            .clip(shape)
            .background(BnbColors.White)
            .border(1.5.dp, BnbColors.Line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 76.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(52.dp).background(item.color, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(item.icon, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(28.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BnbColors.Dark)
            Text(item.subtitle, fontSize = 13.sp, color = BnbColors.Muted)
        }
        Text("›", fontSize = 28.sp, color = BnbColors.Orange, modifier = Modifier.padding(bottom = 3.dp))
    }
}

// ------------------------------------------------------------------ Panel

@Composable
private fun PanelBackButton(onClick: () -> Unit) {
    Box(Modifier.wrapWidth().padding(top = 14.dp)) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .background(BnbColors.White)
                .border(1.5.dp, BnbColors.Line, RoundedCornerShape(50))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(start = 10.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(BnbIcons.Back, contentDescription = null, tint = BnbColors.OliveDeep, modifier = Modifier.size(18.dp))
            Text("Kembali", color = BnbColors.OliveDeep, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String? = null) {
    Text(
        title,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        color = BnbColors.OliveDeep,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().semantics { heading() },
    )
    if (subtitle != null) {
        Text(subtitle, fontSize = 14.sp, color = BnbColors.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun HowPanel() {
    Column(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.wrapWidth()) {
            Column {
                SectionTitle("Cara Pesan", "Pesan lewat aplikasi dalam 4 langkah mudah.")
            }
        }
        Spacer(Modifier.height(18.dp))
        HowToCarousel()
    }
}

@Composable
private fun CardColumn(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(3.dp, shape, ambientColor = Color(0x1A2D2D2D), spotColor = Color(0x1A2D2D2D))
            .clip(shape)
            .background(BnbColors.White)
            .border(1.5.dp, BnbColors.Line, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

@Composable
private fun ContactLink(
    title: String,
    subtitle: String,
    icon: ImageVector,
    background: Brush,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 60.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(42.dp).background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(subtitle, color = Color.White.copy(alpha = 0.92f), fontSize = 12.sp, lineHeight = 15.sp)
        }
    }
}

private fun solid(c: Color) = Brush.linearGradient(listOf(c, c))

@Composable
private fun ContactPanel() {
    val context = LocalContext.current
    fun failed() = Toast.makeText(context, "Tidak ada aplikasi yang bisa membuka tautan ini.", Toast.LENGTH_SHORT).show()
    Column(Modifier.wrapWidth(520.dp).padding(top = 14.dp)) {
        SectionTitle("Kontak Admin")
        Spacer(Modifier.height(16.dp))
        CardColumn {
            ContactLink(
                title = "WhatsApp Admin",
                subtitle = "Chat langsung untuk bertanya atau memesan",
                icon = BnbIcons.WhatsApp,
                background = solid(Color(0xFF1FA855)),
            ) {
                val text = android.net.Uri.encode("Halo Admin BnB Cemilan, saya ingin bertanya.")
                if (!Links.open(context, "https://wa.me/${StoreConfig.WHATSAPP_NUMBER}?text=$text")) failed()
            }
            Text(
                "Nama: $ADMIN_NAME",
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = BnbColors.Dark,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
            )
            ContactLink(
                title = "Kirim Email",
                subtitle = ADMIN_EMAIL,
                icon = BnbIcons.Mail,
                background = solid(BnbColors.Brown),
            ) {
                if (!Links.email(context, ADMIN_EMAIL, "Pertanyaan BnB Cemilan")) failed()
            }
        }
    }
}

@Composable
private fun SocialPanel() {
    val context = LocalContext.current
    fun failed() = Toast.makeText(context, "Tidak ada aplikasi yang bisa membuka tautan ini.", Toast.LENGTH_SHORT).show()
    Column(Modifier.wrapWidth(520.dp).padding(top = 14.dp)) {
        SectionTitle("Sosial Media")
        Spacer(Modifier.height(16.dp))
        CardColumn {
            ContactLink(
                title = "Instagram",
                subtitle = "@anra_bahij",
                icon = BnbIcons.Instagram,
                background = Brush.linearGradient(listOf(Color(0xFFF9A03F), Color(0xFFE1306C), Color(0xFF7B3FE4))),
            ) { if (!Links.open(context, IG_URL)) failed() }
            ContactLink(
                title = "TikTok",
                subtitle = "@anrabahij",
                icon = BnbIcons.TikTok,
                background = solid(Color(0xFF111111)),
            ) { if (!Links.open(context, TIKTOK_URL)) failed() }
        }
    }
}

// ------------------------------------------------------------------ Footer

@Composable
private fun HomeFooter(bottomSpace: Dp) {
    val year = remember { LocalDate.now().year }
    Column(
        Modifier
            .padding(top = 36.dp)
            .fillMaxWidth()
            .background(BnbColors.OliveDeep)
            .padding(top = 28.dp, bottom = 28.dp + bottomSpace),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val shape = RoundedCornerShape(16.dp)
        Box(Modifier.background(BnbColors.Cream, shape).padding(horizontal = 12.dp, vertical = 6.dp)) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = "BnB Cemilan",
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(52.dp).aspectRatio(492f / 512f),
            )
        }
        Text(
            "Pesan Praktis, Pilihan Lebih Banyak!",
            color = BnbColors.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, start = 16.dp, end = 16.dp),
        )
        Text(
            "© $year BnB Cemilan. Hak cipta dilindungi.",
            color = BnbColors.White.copy(alpha = 0.8f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}
