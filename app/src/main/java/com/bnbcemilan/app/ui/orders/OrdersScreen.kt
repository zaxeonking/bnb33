package com.bnbcemilan.app.ui.orders

import com.bnbcemilan.app.ui.components.BnbDialogText
import com.bnbcemilan.app.ui.components.BnbDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import com.bnbcemilan.app.ui.components.TitleBridge
import com.bnbcemilan.app.ui.components.ScrollToTopButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import com.bnbcemilan.app.ui.components.floating
import com.bnbcemilan.app.ui.components.staggerIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.ui.icons.BnbIcons
import androidx.compose.material3.Icon
import com.bnbcemilan.app.core.Money
import com.bnbcemilan.app.core.TimeText
import com.bnbcemilan.app.data.api.OrderReview
import com.bnbcemilan.app.data.store.StoredOrder
import com.bnbcemilan.app.domain.OrderView
import com.bnbcemilan.app.domain.Stage
import com.bnbcemilan.app.domain.StageRules
import com.bnbcemilan.app.domain.model.Product
import com.bnbcemilan.app.ui.components.BnbButton
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * Tab Pesanan: kartu pesanan lokal (maks 20) dengan stepper tahap, item, total, dan tombol penilaian
 * untuk pesanan selesai. Status diperbarui oleh StatusSync (AppRoot meneruskan daftar terbarunya).
 */
@Composable
fun OrdersScreen(
    orders: List<StoredOrder>,
    products: List<Product>,
    onGoMenu: () -> Unit,
    loadReviews: suspend (String) -> List<OrderReview>,
    submitReview: suspend (String, String, Int, String?) -> Unit,
    /** Batalkan pesanan (id). AppRoot memanggil server, memperbarui pesanan lokal, dan menampilkan toast. */
    onCancelOrder: suspend (String) -> Unit,
    bottomSpace: Dp,
    modifier: Modifier = Modifier,
) {
    // Ulasan yang sudah ada per pesanan selesai: orderId -> (productId -> ulasan). Menentukan teks tombol.
    val reviewCache = remember { mutableStateMapOf<String, Map<String, OrderReview>>() }
    var reviewing by remember { mutableStateOf<StoredOrder?>(null) }
    var cancelTarget by remember { mutableStateOf<StoredOrder?>(null) }
    var cancelling by remember { mutableStateOf(false) }

    // Tombol batal hilang sendiri saat pesanan melewati 3 jam: waktu "sekarang" disegarkan tiap menit.
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            now = System.currentTimeMillis()
        }
    }
    val cancelScope = androidx.compose.runtime.rememberCoroutineScope()

    val completedIds = orders.filter { it.stage == Stage.COMPLETED }.map { it.id }
    LaunchedEffect(completedIds) {
        for (id in completedIds) {
            if (reviewCache.containsKey(id)) continue
            try {
                reviewCache[id] = loadReviews(id).associateBy { it.productId }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // diam: tombol tetap \"Beri Penilaian\", sheet akan mencoba memuat lagi
            }
        }
    }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    com.bnbcemilan.app.ui.components.ResetOnTabLeave { listState.scrollToItem(0) }
    val topScope = androidx.compose.runtime.rememberCoroutineScope()
    val showTop by androidx.compose.runtime.remember { androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex >= 1 || listState.firstVisibleItemScrollOffset > 600 } }
    Box(modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
    // Judul "Pesanan Saya" terkunci di atas; hanya daftar pesanan yang scroll.
    // Status diperbarui otomatis selama tab ini terbuka (lihat AppRoot), jadi tak ada tombol Perbarui.
    OrdersHeader()
    LazyColumn(
        state = listState,
        flingBehavior = com.bnbcemilan.app.ui.components.rememberLenisFling(),
        modifier = Modifier.weight(1f).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(top = 16.dp, bottom = bottomSpace + 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (orders.isEmpty()) {
            item(key = "empty") { EmptyOrders(onGoMenu, Modifier.wrapWidth(520.dp)) }
        } else {
            itemsIndexed(orders, key = { _, o -> o.id }) { i, order ->
                OrderCard(
                    order = order,
                    reviewed = reviewCache[order.id]?.isNotEmpty() == true,
                    onReview = { reviewing = order },
                    canCancel = StageRules.canCancel(order.stage, order.createdAt, now),
                    onCancel = { cancelTarget = order },
                    modifier = Modifier.wrapWidth(640.dp).staggerIn(i),
                )
            }
        }
    }
    }
    ScrollToTopButton(
        visible = showTop,
        onClick = { topScope.launch { listState.animateScrollToItem(0) } },
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomSpace + 8.dp),
    )
    }

    cancelTarget?.let { target ->
        BnbDialog(
            title = "Batalkan pesanan?",
            icon = BnbIcons.Trash,
            accent = CancelRed,
            busy = cancelling,
            confirmText = if (cancelling) "Membatalkan\u2026" else "Ya, Batalkan",
            onConfirm = {
                if (!cancelling) {
                    cancelling = true
                    cancelScope.launch {
                        try {
                            onCancelOrder(target.id)
                        } finally {
                            cancelling = false
                            cancelTarget = null
                        }
                    }
                }
            },
            dismissText = "Tidak, Simpan Pesanan",
            onDismiss = { cancelTarget = null },
        ) {
            BnbDialogText("Pesanan ${StageRules.shortId(target.id)} \u00B7 ${Money.formatRp(target.total)}", strong = true)
            BnbDialogText("Pesanan yang sudah dibatalkan tidak bisa dikembalikan.")
        }
    }

    val target = reviewing
    if (target != null) {
        ReviewSheet(
            order = target,
            products = products,
            cached = reviewCache[target.id].orEmpty(),
            loadReviews = loadReviews,
            submit = submitReview,
            onLoaded = { map -> reviewCache[target.id] = map },
            onSaved = { review -> reviewCache[target.id] = reviewCache[target.id].orEmpty() + (review.productId to review) },
            onDismiss = { reviewing = null },
        )
    }
}

private val CancelRed = Color(0xFFB3261E)

@Composable
private fun OrdersHeader(modifier: Modifier = Modifier) {
    // Pita olive berjudul, sama dengan Beranda/Menu/Keranjang.
    TitleBridge("Pesanan Saya", modifier, maxWidth = 640.dp)
}

@Composable
private fun EmptyOrders(onGoMenu: () -> Unit, modifier: Modifier = Modifier) {
    // Kotak putih bergaris, sama dengan keadaan kosong di Keranjang.
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .fillMaxWidth()
            .background(BnbColors.White, shape)
            .border(1.dp, BnbColors.Line.copy(alpha = 0.7f), shape)
            .padding(horizontal = 16.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.floating().size(72.dp).background(
                androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFF6EAD2), Color(0xFFE7D3AE))),
                CircleShape,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(BnbIcons.Orders, contentDescription = null, tint = BnbColors.Brown.copy(alpha = 0.6f), modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text("Belum ada pesanan", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BnbColors.Dark)
        Text(
            "Pesanan yang kamu buat akan muncul di sini, lengkap dengan status terbarunya.",
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = BnbColors.Muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        BnbButton("Lihat Menu", onGoMenu, color = BnbColors.Olive)
    }
}

@Composable
private fun OrderCard(
    order: StoredOrder,
    reviewed: Boolean,
    onReview: () -> Unit,
    canCancel: Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val stage = order.stage
    Column(
        modifier
            .background(BnbColors.White, shape)
            .border(1.5.dp, BnbColors.Line, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(StageRules.shortId(order.id), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = BnbColors.OliveDeep)
                val meta = listOf(TimeText.dateTime(order.createdAt), order.pickup).filter { it.isNotBlank() }.joinToString(" \u00B7 ")
                if (meta.isNotEmpty()) Text(meta, fontSize = 12.sp, color = BnbColors.Muted)
            }
            StageChip(order)
        }

        val qrisCancel = StageRules.isQrisCancel(order.payment, order.status, order.refund) && stage == Stage.CANCELLED
        val refunded = qrisCancel && order.refund == StageRules.REFUND_DONE
        if (qrisCancel) {
            // v28: Pesanan -> Dibatalkan -> Refund -> Selesai. Langkah "Refund" aktif sampai admin menandai sudah direfund.
            Stepper(
                labels = OrderView.REFUND_STEPS,
                current = if (refunded) OrderView.REFUND_STEPS.lastIndex else OrderView.REFUND_PENDING_INDEX,
                allDone = refunded,
            )
        } else if (stage != null && stage != Stage.CANCELLED) {
            Stepper(OrderView.stepLabels(order.pickup), OrderView.stepIndex(stage), allDone = stage == Stage.COMPLETED)
        } else if (stage == null) {
            Text(
                "Status: " + StageRules.stageLabel(null, order.pickup, order.status),
                fontSize = 13.sp,
                color = BnbColors.Muted,
            )
        }

        StageRules.refundNote(order.payment, order.status, order.refund)?.let { note ->
            Text(note, fontSize = 12.5.sp, lineHeight = 17.5.sp, color = BnbColors.Muted)
            if (!refunded) RefundWhatsAppButton(order)   // hilang otomatis setelah admin menandai sudah direfund
        }

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            order.items.forEach { item ->
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        "${item.qty}\u00D7",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = BnbColors.Muted,
                        modifier = Modifier.width(34.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(item.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = BnbColors.Dark)
                        item.variant?.takeIf { it.isNotBlank() }?.let {
                            Text(it, fontSize = 12.sp, lineHeight = 17.sp, color = BnbColors.Muted)
                        }
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Total", fontSize = 14.sp, color = BnbColors.Muted, modifier = Modifier.weight(1f))
            Text(Money.formatRp(order.total), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.Dark)
        }

        if (canCancel) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .border(1.5.dp, CancelRed.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                    .clickable(role = Role.Button, onClick = onCancel),
                contentAlignment = Alignment.Center,
            ) {
                Text("Batalkan Pesanan", color = CancelRed, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            }
        }

        if (stage == Stage.COMPLETED) {
            BnbButton(
                text = if (reviewed) "Ubah Penilaian" else "Beri Penilaian",
                onClick = onReview,
                color = BnbColors.Olive,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun StageChip(order: StoredOrder) {
    val stage = order.stage
    val (bg, fg) = when (stage) {
        Stage.PENDING -> Color(0xFFFFF4E0) to BnbColors.OrangeDeep
        Stage.PROCESSING -> Color(0xFFFFE9C7) to BnbColors.OrangeDeep
        Stage.READY -> Color(0xFFE6EFD3) to BnbColors.OliveDeep
        Stage.COMPLETED -> BnbColors.Olive.copy(alpha = 0.22f) to BnbColors.OliveDeep
        Stage.CANCELLED -> Color(0xFFF8E3E0) to CancelRed
        null -> Color(0xFFEFEAE0) to BnbColors.Muted
    }
    Text(
        StageRules.stageLabel(stage, order.pickup, order.status),
        color = fg,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .background(bg, RoundedCornerShape(999.dp))
            .padding(horizontal = 11.dp, vertical = 5.dp),
    )
}

/** Stepper 4 tahap: garis penghubung + titik (centang untuk yang terlewati, oranye untuk yang sedang berjalan). */
@Composable
private fun Stepper(labels: List<String>, current: Int, allDone: Boolean) {
    val summary = "Tahap pesanan: ${labels[current]}, langkah ${current + 1} dari ${labels.size}"
    Row(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = summary },
    ) {
        labels.forEachIndexed { i, label ->
            val reached = i <= current
            val done = i < current || allDone
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(if (i == 0) Color.Transparent else if (reached) BnbColors.Olive else BnbColors.Line),
                    )
                    Box(
                        Modifier
                            .size(22.dp)
                            .background(
                                when {
                                    done -> BnbColors.Olive
                                    i == current -> BnbColors.Orange
                                    else -> BnbColors.Line
                                },
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (done) {
                            Icon(BnbIcons.Check, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(13.dp))
                        } else if (i == current) {
                            Box(Modifier.size(8.dp).background(BnbColors.White, CircleShape))
                        }
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                if (i == labels.lastIndex) Color.Transparent
                                else if (i < current) BnbColors.Olive else BnbColors.Line,
                            ),
                    )
                }
                Text(
                    label,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = if (i == current) FontWeight.Bold else FontWeight.Normal,
                    color = if (reached) BnbColors.Dark else BnbColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
        }
    }
}

/** Tombol "Chat Admin (Refund)" (web v27): membuka WhatsApp admin dengan pesan berisi id pesanan + total. Warna ikut tema app (Olive), bukan hijau WhatsApp. */
@Composable
private fun RefundWhatsAppButton(order: StoredOrder) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Row(
        Modifier
            .defaultMinSize(minHeight = 44.dp)
            .background(BnbColors.Olive, RoundedCornerShape(999.dp))
            .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                val url = com.bnbcemilan.app.domain.Receipt.whatsappUrl(StageRules.refundMessage(order.id, order.total))
                if (!com.bnbcemilan.app.ui.components.Links.open(context, url)) {
                    android.widget.Toast.makeText(context, "Tidak ada aplikasi yang bisa membuka tautan ini.", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(BnbIcons.WhatsApp, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        Text("Chat Admin (Refund)", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
    }
}
