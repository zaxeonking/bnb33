package com.bnbcemilan.app.ui.cart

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
import com.bnbcemilan.app.data.repo.CatalogState
import com.bnbcemilan.app.data.repo.CatalogStatus
import com.bnbcemilan.app.domain.CartRules
import com.bnbcemilan.app.domain.PayMethod
import com.bnbcemilan.app.domain.model.CartEntry
import com.bnbcemilan.app.domain.model.CartLine
import com.bnbcemilan.app.ui.components.BnbButton
import com.bnbcemilan.app.ui.components.Clipboard
import com.bnbcemilan.app.ui.components.ErrorState
import com.bnbcemilan.app.ui.components.LoadingState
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
) {
    val context = LocalContext.current
    val step = checkout.step

    val catalog = remember(catalogState.products) { catalogState.catalog }
    val lines = remember(catalog, entries) { CartRules.lines(catalog, entries) }
    val total = remember(lines) { lines.sumOf { it.subtotal } }
    val count = remember(entries) { CartRules.count(entries) }
    val catalogReady = catalogState.status == CatalogStatus.READY || catalogState.products.isNotEmpty()

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val footerBottom = if (imeVisible) 0.dp else bottomSpace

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

    Column(modifier.fillMaxSize().imePadding()) {
        TitleRow(
            title = when (step) {
                CartStep.CART -> "Keranjang"
                CartStep.SKELETON, CartStep.CHECKOUT -> "Detail Pesanan"
                CartStep.SUCCESS -> "Pesanan Dikirim"
            },
            showBack = step == CartStep.CHECKOUT || step == CartStep.SKELETON,
            backEnabled = step == CartStep.CHECKOUT && !checkout.submitting,
            skeletonTitle = step == CartStep.SKELETON,
            onBack = { checkout.showCart() },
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
                                checkout.showMessage(if (ok) "Struk disalin \u2713" else "Struk gagal disalin.", 2500L)
                            },
                            onGoMenu = {
                                checkout.showCart()
                                onGoMenu()
                            },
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
                Skel(height = 48.dp, radius = 14.dp)
            }
            step == CartStep.CART && lines.isNotEmpty() -> FooterBox(footerBottom) {
                TotalRow("Total pembayaran ($count item)", total)
                BnbButton("Lanjut Pesan", { checkout.goCheckout() }, Modifier.fillMaxWidth())
            }
            step == CartStep.CART && entries.isEmpty() -> FooterBox(footerBottom) {
                BnbButton("Lihat Menu", onGoMenu, Modifier.fillMaxWidth(), color = BnbColors.Olive)
            }
            step == CartStep.CHECKOUT -> FooterBox(footerBottom) {
                TotalRow("Total pembayaran", total)
                val label = when {
                    !checkout.submitting -> "PESAN SEKARANG"
                    checkout.payMethod == PayMethod.QRIS -> "MENGUNGGAH BUKTI..."
                    else -> "MENYIMPAN PESANAN..."
                }
                BnbButton(label, { checkout.submit(lines) }, Modifier.fillMaxWidth(), enabled = !checkout.submitting)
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
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Row(Modifier.wrapWidth(520.dp).padding(top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (showBack) {
                // Saat kerangka, tombol tetap menempati ruangnya tapi tak terlihat (layout tidak melompat).
                Box(
                    Modifier
                        .size(44.dp)
                        .alpha(if (skeletonTitle) 0f else if (backEnabled) 1f else 0.4f)
                        .clickable(enabled = backEnabled, role = Role.Button, onClick = onBack)
                        .semantics { contentDescription = "Kembali ke keranjang" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("\u2039", fontSize = 32.sp, color = BnbColors.OliveDeep, fontWeight = FontWeight.Bold)
                }
            }
            if (skeletonTitle) {
                Skel(height = 24.dp, widthFraction = 0.55f)
            } else {
                Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = BnbColors.OliveDeep)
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
            LoadingState("Memuat keranjang\u2026")
        }
        return
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.wrapWidth(520.dp).padding(bottom = 16.dp)) {
            if (lines.isEmpty()) {
                EmptyCart()
            } else {
                lines.forEachIndexed { i, line ->
                    CartLineRow(line, onInc, onDec, onRemove)
                    if (i < lines.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(BnbColors.Line))
                }
            }
        }
    }
}

@Composable
private fun EmptyCart() {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .background(BnbColors.White, shape)
            .border(1.5.dp, BnbColors.Line, shape)
            .padding(horizontal = 16.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text("\uD83D\uDED2", fontSize = 40.sp)
        Text("Keranjang masih kosong", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BnbColors.Dark)
        Text("Yuk pilih jajanan favoritmu!", fontSize = 14.sp, color = BnbColors.Muted, textAlign = TextAlign.Center)
    }
}

@Composable
private fun CartLineRow(
    line: CartLine,
    onInc: (String) -> Unit,
    onDec: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(line.name, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, lineHeight = 19.sp, color = BnbColors.Dark)
                if (line.variantLabel.isNotEmpty()) {
                    Text(
                        line.variantLabel,
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BnbColors.Brown,
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .background(androidx.compose.ui.graphics.Color(0xFFEFE7D6), RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 1.dp),
                    )
                }
                Text("${Money.formatRp(line.unitPrice)} / item", fontSize = 12.5.sp, color = BnbColors.Muted, modifier = Modifier.padding(top = 3.dp))
            }
            Text(Money.formatRp(line.subtotal), fontWeight = FontWeight.Bold, color = BnbColors.Olive, textAlign = TextAlign.End)
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            QtyStepper(line, onInc, onDec)
            Text(
                "Hapus",
                fontSize = 13.sp, fontWeight = FontWeight.Medium, color = ErrorRed,
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .clickable(role = Role.Button, onClickLabel = "Hapus ${line.name}") { onRemove(line.key) }
                    .padding(horizontal = 6.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun QtyStepper(line: CartLine, onInc: (String) -> Unit, onDec: (String) -> Unit) {
    val pill = RoundedCornerShape(999.dp)
    Row(
        Modifier
            .background(BnbColors.White, pill)
            .border(1.5.dp, BnbColors.Line, pill)
            .padding(3.dp)
            .semantics { contentDescription = "Jumlah ${line.name}" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        StepperButton("\u2212", "Kurangi") { onDec(line.key) }
        Text(line.qty.toString(), fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.width(28.dp))
        StepperButton("+", "Tambah") { onInc(line.key) }
    }
}

@Composable
private fun StepperButton(symbol: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .background(BnbColors.Cream, CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, fontSize = 20.sp, color = BnbColors.Dark)
    }
}

@Composable
private fun CheckoutSkeleton() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.wrapWidth(520.dp).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(2) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Skel(height = 13.dp, widthFraction = 0.34f, radius = 6.dp)
                    Skel(height = 50.dp, radius = 12.dp)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Skel(height = 13.dp, widthFraction = 0.34f, radius = 6.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Skel(Modifier.weight(1f), height = 48.dp, radius = 12.dp)
                    Skel(Modifier.weight(1f), height = 48.dp, radius = 12.dp)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Skel(height = 13.dp, widthFraction = 0.34f, radius = 6.dp)
                Skel(height = 76.dp, radius = 12.dp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Skel(height = 13.dp, widthFraction = 0.34f, radius = 6.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Skel(Modifier.weight(1f), height = 48.dp, radius = 12.dp)
                    Skel(Modifier.weight(1f), height = 48.dp, radius = 12.dp)
                }
            }
            repeat(3) { Skel(height = 13.dp, radius = 6.dp) }
        }
    }
}

@Composable
private fun TotalRow(label: String, total: Long) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(label, fontSize = 14.sp, color = BnbColors.Muted, modifier = Modifier.weight(1f))
        Text(Money.formatRp(total), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.Dark)
    }
}

/** Kaki tetap: garis tipis di atas, isi di tengah (maks 520dp), lalu ruang untuk tab bar melayang. */
@Composable
private fun FooterBox(bottomSpace: Dp, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(BnbColors.Cream)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(BnbColors.Line))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.wrapWidth(520.dp).padding(top = 12.dp), content = content)
        }
        Spacer(Modifier.height(if (bottomSpace > 0.dp) bottomSpace else 12.dp))
    }
}
