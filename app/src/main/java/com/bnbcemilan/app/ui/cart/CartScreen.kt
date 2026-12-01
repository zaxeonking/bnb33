package com.bnbcemilan.app.ui.cart

import com.bnbcemilan.app.ui.components.popIn

import androidx.compose.animation.animateContentSize

import com.bnbcemilan.app.ui.icons.BnbIcons
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.core.Money
import androidx.compose.animation.togetherWith
import com.bnbcemilan.app.ui.components.floating
import com.bnbcemilan.app.ui.components.staggerIn
import com.bnbcemilan.app.data.repo.CatalogState
import com.bnbcemilan.app.data.repo.CatalogStatus
import com.bnbcemilan.app.domain.CartRules
import com.bnbcemilan.app.domain.PayMethod
import com.bnbcemilan.app.domain.model.CartEntry
import com.bnbcemilan.app.domain.model.CartLine
import com.bnbcemilan.app.ui.components.TitleBridge
import com.bnbcemilan.app.ui.components.BnbButton
import com.bnbcemilan.app.ui.components.Clipboard
import com.bnbcemilan.app.ui.components.ErrorState
import com.bnbcemilan.app.ui.components.LoadingState
import com.bnbcemilan.app.ui.components.Skel
import com.bnbcemilan.app.ui.components.CartSkeleton
import com.bnbcemilan.app.ui.components.WhatsApp
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.delay

private const val SKELETON_MS = 750L

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Tab Keranjang: daftar baris -> (kerangka) -> Detail Pesanan -> layar sukses.
 * Seluruh state form ada di [CheckoutState]; layar ini hanya menggambar dan meneruskan aksi.
 */
@Composable
fun CartScreen(
    checkout: CheckoutState,
    catalogState: CatalogState,
    entries: List<CartEntry>,
    onInc: (String) -> Unit,
    onDec: (String) -> Unit,
    onRemove: (String) -> Unit,
    onRetryCatalog: () -> Unit,
    onGoMenu: () -> Unit,
    bottomSpace: Dp,
    modifier: Modifier = Modifier,
    onClear: () -> Unit = {},
) {
    val context = LocalContext.current
    val step = checkout.step
    var confirmClear by remember { mutableStateOf(false) }

    val catalog = remember(catalogState.products) { catalogState.catalog }
    val lines = remember(catalog, entries) { CartRules.lines(catalog, entries) }
    val total = remember(lines) { lines.sumOf { it.subtotal } }
    val count = remember(entries) { CartRules.count(entries) }
    val catalogReady = catalogState.status == CatalogStatus.READY || catalogState.products.isNotEmpty()

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    // Di checkout tab bar disembunyikan, jadi kaki cukup memberi ruang untuk bilah navigasi sistem.
    val inCheckout = step == CartStep.CHECKOUT || step == CartStep.SKELETON
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val footerBottom = when {
        imeVisible -> 0.dp
        inCheckout -> navInset + 12.dp
        else -> bottomSpace
    }

    // Tombol Kembali: tutup keypad -> kembali ke keranjang (tidak saat mengirim) -> (lainnya ke AppRoot).
    BackHandler(enabled = step == CartStep.CHECKOUT && checkout.keypadOpen) { checkout.closeKeypad() }
    BackHandler(enabled = (step == CartStep.CHECKOUT || step == CartStep.SKELETON) && !checkout.keypadOpen) {
        if (!checkout.submitting) checkout.showCart()
    }

    // Meninggalkan tab = menutup panel (form tetap tersimpan). Rotasi layar tidak dihitung meninggalkan.
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        onDispose { if (activity?.isChangingConfigurations != true) checkout.onLeave() }
    }

    // Kerangka ±0,75 dtk lalu form asli.
    LaunchedEffect(step) {
        if (step == CartStep.SKELETON) {
            delay(SKELETON_MS)
            checkout.finishSkeleton()
        }
    }

    // Keranjang habis saat checkout (mis. menu dihapus admin): kembali ke keranjang.
    LaunchedEffect(lines.isEmpty(), catalogReady, step) {
        if (lines.isEmpty() && catalogReady && (step == CartStep.CHECKOUT || step == CartStep.SKELETON)) checkout.showCart()
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = BnbColors.White,
            title = { Text("Kosongkan keranjang?", fontWeight = FontWeight.Bold, color = BnbColors.OliveDeep) },
            text = { Text("Semua item di keranjang akan dihapus.", color = BnbColors.Muted) },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; onClear() }) { Text("Kosongkan", color = ErrorRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Batal", color = BnbColors.Dark) }
            },
        )
    }

    Column(modifier.fillMaxSize().imePadding()) {
        TitleRow(
            title = when (step) {
                CartStep.CART -> "Keranjang"
                CartStep.SKELETON, CartStep.CHECKOUT -> "Checkout"
                CartStep.SUCCESS -> "Pesanan Dikirim"
            },
            showBack = step == CartStep.CHECKOUT || step == CartStep.SKELETON,
            backEnabled = step == CartStep.CHECKOUT && !checkout.submitting,
            skeletonTitle = step == CartStep.SKELETON,
            onBack = { checkout.showCart() },
            showClear = step == CartStep.CART && lines.isNotEmpty(),
            onClear = { confirmClear = true },
            showLock = step == CartStep.CHECKOUT,
            // Header utama tampil (keranjang/sukses): judul duduk di pita olive seperti Beranda & Menu.
            bridge = step == CartStep.CART || step == CartStep.SUCCESS,
        )

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (step) {
                CartStep.CART -> CartBody(
                    lines = lines,
                    hasEntries = entries.isNotEmpty(),
                    catalogState = catalogState,
                    catalogReady = catalogReady,
                    onInc = onInc,
                    onDec = onDec,
                    onRemove = onRemove,
                    onRetryCatalog = onRetryCatalog,
                    onGoMenu = onGoMenu,
                )
                CartStep.SKELETON -> CheckoutSkeleton()
                CartStep.CHECKOUT -> CheckoutForm(checkout, lines, total)
                CartStep.SUCCESS -> {
                    val info = checkout.success
                    if (info != null) {
                        SuccessView(
                            info = info,
                            onOpenWhatsApp = {
                                when (WhatsApp.open(context, info.waUrl, info.receipt)) {
                                    WhatsApp.Outcome.OPENED -> Unit
                                    WhatsApp.Outcome.COPIED -> checkout.showMessage("WhatsApp tidak bisa dibuka. Struk disalin, tempel di WhatsApp.", 4000L)
                                    WhatsApp.Outcome.FAILED -> checkout.showMessage("WhatsApp tidak bisa dibuka.", 3000L)
                                }
                            },
                            onCopyReceipt = {
                                val ok = Clipboard.copy(context, "Struk pesanan", info.receipt)
                                checkout.showMessage(if (ok) "Struk disalin." else "Struk gagal disalin.", 2500L)
                            },
                            onGoMenu = {
                                checkout.showCart()
                                onGoMenu()
                            },
                            bottomSpace = bottomSpace,
                        )
                    }
                }
            }
        }

        // ---- kaki: total + tombol, atau keypad kelas
        when {
            step == CartStep.CHECKOUT && checkout.keypadOpen -> {
                Box(Modifier.fillMaxWidth().background(BnbColors.White).navigationBarsPadding()) {
                    KelasKeypad(
                        current = checkout.kelas,
                        onKey = { checkout.kelasPress(it) },
                        onDelete = { checkout.kelasDelete() },
                        onDone = { checkout.kelasDone() },
                    )
                }
            }
            step == CartStep.SUCCESS -> Unit
            step == CartStep.SKELETON -> FooterBox(footerBottom) {
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Skel(height = 14.dp, widthFraction = 0.4f, radius = 6.dp)
                    Skel(height = 26.dp, widthFraction = 0.38f)
                }
                Skel(height = 54.dp, radius = 22.dp)
            }
            step == CartStep.CART && lines.isNotEmpty() -> FooterBox(footerBottom) {
                TotalRow("Total pembayaran ($count item)", total)
                BnbButton("Lanjut Pesan", { checkout.goCheckout() }, Modifier.fillMaxWidth(), trailingIcon = BnbIcons.Arrow)
            }
            step == CartStep.CHECKOUT -> FooterBox(footerBottom) {
                TotalRow("Total Pembayaran", total, strong = true)
                SlideToOrder(
                    submitting = checkout.submitting,
                    onSlideComplete = { checkout.validateForm(lines) },
                    onConfirm = { checkout.submit(lines) },
                    onCancel = { checkout.showCart() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            else -> Unit
        }
    }
}

// ------------------------------------------------------------------------------------ bagian layar

@Composable
private fun TitleRow(
    title: String,
    showBack: Boolean,
    backEnabled: Boolean,
    skeletonTitle: Boolean,
    onBack: () -> Unit,
    showClear: Boolean,
    onClear: () -> Unit,
    showLock: Boolean = false,
    bridge: Boolean = false,
) {
    if (bridge) {
        TitleBridge(
            title,
            Modifier.padding(bottom = 8.dp),
        ) {
            if (showClear) {
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .size(44.dp)
                        .clickable(role = Role.Button, onClickLabel = "Kosongkan keranjang", onClick = onClear),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(BnbIcons.Trash, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
        return
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.wrapWidth(520.dp).height(56.dp)) {
            if (showBack) {
                // Saat kerangka, tombol tetap menempati ruangnya tapi tak terlihat (layout tidak melompat).
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .size(44.dp)
                        .alpha(if (skeletonTitle) 0f else if (backEnabled) 1f else 0.4f)
                        .clickable(enabled = backEnabled, role = Role.Button, onClick = onBack)
                        .semantics { contentDescription = "Kembali ke keranjang" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(BnbIcons.Back, contentDescription = null, tint = BnbColors.OliveDeep, modifier = Modifier.size(24.dp))
                }
            }
            if (skeletonTitle) {
                Skel(Modifier.align(Alignment.Center), height = 24.dp, widthFraction = 0.45f)
            } else if (title.isNotEmpty()) {
                Text(
                    title,
                    fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = BnbColors.OliveDeep,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            if (showLock) {
                Box(Modifier.align(Alignment.CenterEnd).size(44.dp), contentAlignment = Alignment.Center) {
                    Icon(BnbIcons.Lock, contentDescription = null, tint = BnbColors.OliveDeep, modifier = Modifier.size(22.dp))
                }
            }
            if (showClear) {
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .size(44.dp)
                        .clickable(role = Role.Button, onClickLabel = "Kosongkan keranjang", onClick = onClear),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(BnbIcons.Trash, contentDescription = null, tint = BnbColors.OliveDeep, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
private fun CartBody(
    lines: List<CartLine>,
    hasEntries: Boolean,
    catalogState: CatalogState,
    catalogReady: Boolean,
    onInc: (String) -> Unit,
    onDec: (String) -> Unit,
    onRemove: (String) -> Unit,
    onRetryCatalog: () -> Unit,
    onGoMenu: () -> Unit,
) {
    // Keranjang tersimpan tetapi katalog belum ada: jangan tampilkan "kosong" yang menyesatkan.
    if (hasEntries && !catalogReady) {
        if (catalogState.status == CatalogStatus.ERROR) {
            ErrorState(
                message = catalogState.error ?: "Periksa koneksi internet Anda lalu coba lagi.",
                onRetry = onRetryCatalog,
                retrying = catalogState.refreshing,
            )
        } else {
            CartSkeleton()
        }
        return
    }

    val cartScroll = rememberScrollState()
    com.bnbcemilan.app.ui.components.ResetOnTabLeave { cartScroll.scrollTo(0) }
    Column(
        Modifier.fillMaxSize().verticalScroll(cartScroll, flingBehavior = com.bnbcemilan.app.ui.components.rememberLenisFling()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            // Hapus item: kartu di bawahnya naik halus, bukan melompat.
            Modifier.wrapWidth(520.dp).padding(top = 6.dp, bottom = 16.dp)
                .animateContentSize(androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (lines.isEmpty()) {
                EmptyCart(onGoMenu)
            } else {
                lines.forEachIndexed { i, line ->
                    androidx.compose.runtime.key(line.key) {
                        Box(Modifier.staggerIn(i)) { CartLineCard(line, onInc, onDec, onRemove) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCart(onGoMenu: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .popIn()
            .padding(top = 6.dp)
            .fillMaxWidth()
            .background(BnbColors.White, shape)
            .border(1.dp, BnbColors.Line.copy(alpha = 0.7f), shape)
            .padding(horizontal = 16.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.floating().size(72.dp).background(Brush.linearGradient(listOf(Color(0xFFF6EAD2), Color(0xFFE7D3AE))), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(BnbIcons.Cart, contentDescription = null, tint = BnbColors.Brown.copy(alpha = 0.6f), modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text("Keranjang masih kosong", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BnbColors.Dark)
        Text("Yuk pilih jajanan favoritmu!", fontSize = 14.sp, color = BnbColors.Muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        BnbButton("Lihat Menu", onGoMenu, color = BnbColors.Olive)
    }
}

/** Kartu satu item (tanpa gambar): nama + variasi + harga di kiri, hapus di kanan atas, stepper di kanan bawah. */
@Composable
private fun CartLineCard(
    line: CartLine,
    onInc: (String) -> Unit,
    onDec: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(2.dp, shape, clip = false, ambientColor = Color(0x1A2D2D2D), spotColor = Color(0x1A2D2D2D))
            .background(BnbColors.White.copy(alpha = 0.95f), shape)
            .border(1.dp, BnbColors.Line.copy(alpha = 0.7f), shape)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f).heightIn(min = 64.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        line.name,
                        fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 22.sp, color = BnbColors.Dark,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    if (line.variantLabel.isNotEmpty()) {
                        Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(BnbIcons.Star, contentDescription = null, tint = BnbColors.Orange, modifier = Modifier.size(11.dp))
                            Text(line.variantLabel, fontSize = 14.sp, color = BnbColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Box(
                    Modifier
                        .size(32.dp)
                        .clickable(role = Role.Button, onClickLabel = "Hapus ${line.name}") { onRemove(line.key) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(BnbIcons.Trash, contentDescription = null, tint = BnbColors.Muted, modifier = Modifier.size(18.dp))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    Text(
                        Money.formatRp(line.subtotal),
                        fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = BnbColors.OliveDeep, maxLines = 1,
                    )
                    if (line.qty > 1) {
                        Text("${Money.formatRp(line.unitPrice)} / item", fontSize = 13.sp, color = BnbColors.Muted, maxLines = 1)
                    }
                }
                QtyStepper(line, onInc, onDec)
            }
        }
    }
}

@Composable
private fun QtyStepper(line: CartLine, onInc: (String) -> Unit, onDec: (String) -> Unit) {
    val pill = RoundedCornerShape(999.dp)
    Row(
        Modifier
            .background(BnbColors.Cream, pill)
            .border(1.dp, BnbColors.Line, pill)
            .padding(2.dp)
            .semantics { contentDescription = "Jumlah ${line.name}" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepperButton(BnbIcons.Minus, "Kurangi") { onDec(line.key) }
        // Angka naik bila bertambah, turun bila berkurang.
        androidx.compose.animation.AnimatedContent(
            targetState = line.qty,
            modifier = Modifier.width(30.dp),
            transitionSpec = {
                val up = targetState > initialState
                (androidx.compose.animation.slideInVertically { h -> if (up) h else -h } + androidx.compose.animation.fadeIn()) togetherWith
                    (androidx.compose.animation.slideOutVertically { h -> if (up) -h else h } + androidx.compose.animation.fadeOut())
            },
            label = "qty",
        ) { q ->
            Text(q.toString(), fontWeight = FontWeight.Bold, fontSize = 17.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        StepperButton(BnbIcons.Plus, "Tambah") { onInc(line.key) }
    }
}

@Composable
private fun StepperButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = BnbColors.OliveDeep, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun CheckoutSkeleton() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState(), flingBehavior = com.bnbcemilan.app.ui.components.rememberLenisFling()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.wrapWidth(520.dp).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(2) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Skel(height = 13.dp, widthFraction = 0.34f, radius = 6.dp)
                    Skel(height = 60.dp, radius = 18.dp)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Skel(height = 13.dp, widthFraction = 0.34f, radius = 6.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Skel(Modifier.weight(1f), height = 52.dp, radius = 18.dp)
                    Skel(Modifier.weight(1f), height = 52.dp, radius = 18.dp)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Skel(height = 13.dp, widthFraction = 0.34f, radius = 6.dp)
                Skel(height = 76.dp, radius = 18.dp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Skel(height = 13.dp, widthFraction = 0.34f, radius = 6.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Skel(Modifier.weight(1f), height = 52.dp, radius = 18.dp)
                    Skel(Modifier.weight(1f), height = 52.dp, radius = 18.dp)
                }
            }
            repeat(3) { Skel(height = 13.dp, radius = 6.dp) }
        }
    }
}

@Composable
private fun TotalRow(label: String, total: Long, strong: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            label, fontSize = if (strong) 15.sp else 14.sp,
            fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
            color = if (strong) BnbColors.Dark else BnbColors.Muted, modifier = Modifier.weight(1f),
        )
        Text(Money.formatRp(total), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = if (strong) BnbColors.OliveDeep else BnbColors.Dark)
    }
}

/** Kaki tetap: garis tipis di atas, isi di tengah (maks 520dp), lalu ruang untuk tab bar melayang. */
@Composable
private fun FooterBox(bottomSpace: Dp, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val top = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(8.dp, top, clip = false, ambientColor = Color(0x1F2D2D2D), spotColor = Color(0x1F2D2D2D))
            .background(BnbColors.White, top),
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.wrapWidth(520.dp).padding(top = 16.dp), content = content)
        }
        Spacer(Modifier.height(if (bottomSpace > 0.dp) bottomSpace else 12.dp))
    }
}
