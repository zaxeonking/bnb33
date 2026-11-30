package com.bnbcemilan.app.ui.orders

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.data.api.ApiErrors
import com.bnbcemilan.app.data.api.ApiException
import com.bnbcemilan.app.data.api.OrderReview
import com.bnbcemilan.app.data.store.StoredOrder
import com.bnbcemilan.app.domain.ReviewRules
import com.bnbcemilan.app.domain.ReviewTarget
import com.bnbcemilan.app.domain.StageRules
import com.bnbcemilan.app.domain.model.Product
import com.bnbcemilan.app.ui.cart.BnbTextField
import com.bnbcemilan.app.ui.cart.FieldError
import com.bnbcemilan.app.ui.components.BnbButton
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private enum class SendState { IDLE, SENDING, SAVED }

private enum class LoadState { LOADING, READY, FAILED }

/**
 * Penilaian pesanan selesai: satu kartu per produk (varian berbeda = satu ulasan), bintang 1-5 wajib,
 * komentar maks 500. Ulasan yang sudah ada dimuat dan bisa diubah (kirim ulang = ubah).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewSheet(
    order: StoredOrder,
    products: List<Product>,
    cached: Map<String, OrderReview>,
    loadReviews: suspend (String) -> List<OrderReview>,
    submit: suspend (String, String, Int, String?) -> Unit,
    onLoaded: (Map<String, OrderReview>) -> Unit,
    onSaved: (OrderReview) -> Unit,
    onDismiss: () -> Unit,
) {
    val targets = remember(order.id, products) { ReviewRules.targets(order.items, products) }
    val ratings = remember(order.id) { mutableStateMapOf<String, Int>() }
    val comments = remember(order.id) { mutableStateMapOf<String, String>() }
    val sendStates = remember(order.id) { mutableStateMapOf<String, SendState>() }
    val errors = remember(order.id) { mutableStateMapOf<String, String>() }
    val existing = remember(order.id) { mutableStateMapOf<String, Boolean>() }
    var loadState by remember(order.id) { mutableStateOf(LoadState.LOADING) }
    var attempt by remember(order.id) { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    // Isi awal dari ulasan yang sudah ada, tanpa menimpa apa yang sedang diketik pengguna.
    fun seed(map: Map<String, OrderReview>) {
        map.values.forEach { r ->
            existing[r.productId] = true
            if (!ratings.containsKey(r.productId)) ratings[r.productId] = r.rating
            if (!comments.containsKey(r.productId)) comments[r.productId] = r.comment.orEmpty()
        }
    }

    LaunchedEffect(order.id) { seed(cached) }
    LaunchedEffect(order.id, attempt) {
        loadState = LoadState.LOADING
        try {
            val map = loadReviews(order.id).associateBy { it.productId }
            seed(map)
            onLoaded(map)
            loadState = LoadState.READY
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            loadState = LoadState.FAILED
        }
    }

    fun send(t: ReviewTarget) {
        val pid = t.productId
        if (sendStates[pid] == SendState.SENDING) return
        val rating = ratings[pid] ?: 0
        if (rating !in 1..5) {
            errors[pid] = ReviewRules.ERR_NO_RATING
            return
        }
        errors.remove(pid)
        sendStates[pid] = SendState.SENDING
        val comment = ReviewRules.commentOrNull(comments[pid].orEmpty())
        scope.launch {
            try {
                submit(order.id, pid, rating, comment)
                sendStates[pid] = SendState.SAVED
                existing[pid] = true
                onSaved(OrderReview(pid, rating, comment))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                sendStates[pid] = SendState.IDLE
                errors[pid] = (e as? ApiException)?.let { ReviewRules.errorMessage(it) } ?: ApiErrors.MSG_UNKNOWN
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = BnbColors.Cream,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Beri Penilaian", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = BnbColors.OliveDeep)
            Text(
                "Pesanan ${StageRules.shortId(order.id)} \u00B7 ulasan tampil tanpa namamu.",
                fontSize = 13.sp,
                color = BnbColors.Muted,
            )

            when (loadState) {
                LoadState.LOADING -> Text("Memuat ulasanmu…", fontSize = 12.5.sp, color = BnbColors.Muted)
                LoadState.FAILED -> Text(
                    "Ulasan sebelumnya belum bisa dimuat. Ketuk untuk coba lagi.",
                    fontSize = 12.5.sp,
                    color = BnbColors.OrangeDeep,
                    modifier = Modifier.clickable(role = Role.Button) { attempt++ },
                )
                LoadState.READY -> Unit
            }

            if (targets.isEmpty()) {
                Text(
                    "Produk di pesanan ini tidak bisa dinilai.",
                    fontSize = 14.sp,
                    color = BnbColors.Muted,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }

            targets.forEach { t ->
                val pid = t.productId
                val state = sendStates[pid] ?: SendState.IDLE
                ReviewCard(
                    name = t.name,
                    rating = ratings[pid] ?: 0,
                    comment = comments[pid].orEmpty(),
                    state = state,
                    hasExisting = existing[pid] == true,
                    error = errors[pid],
                    onRating = {
                        ratings[pid] = it
                        errors.remove(pid)
                        if (state == SendState.SAVED) sendStates[pid] = SendState.IDLE
                    },
                    onComment = {
                        comments[pid] = it
                        if (state == SendState.SAVED) sendStates[pid] = SendState.IDLE
                    },
                    onSend = { send(t) },
                )
            }
        }
    }
}

@Composable
private fun ReviewCard(
    name: String,
    rating: Int,
    comment: String,
    state: SendState,
    hasExisting: Boolean,
    error: String?,
    onRating: (Int) -> Unit,
    onComment: (String) -> Unit,
    onSend: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .background(BnbColors.White, shape)
            .border(1.5.dp, BnbColors.Line, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BnbColors.Dark)
        StarPicker(rating, onRating)
        BnbTextField(
            value = comment,
            onValueChange = onComment,
            placeholder = "Tulis komentar (opsional)",
            maxLength = ReviewRules.MAX_COMMENT,
            singleLine = false,
            minLines = 3,
            maxLines = 6,
        )
        Text(
            "${comment.length}/${ReviewRules.MAX_COMMENT}",
            fontSize = 11.5.sp,
            color = BnbColors.Muted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )
        FieldError(error)
        if (state == SendState.SAVED) {
            Text("Penilaian tersimpan. Terima kasih!", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = BnbColors.Olive)
        }
        BnbButton(
            text = when {
                state == SendState.SENDING -> "Mengirim…"
                hasExisting -> "Simpan Perubahan"
                else -> "Kirim Penilaian"
            },
            onClick = onSend,
            enabled = state != SendState.SENDING,
            color = BnbColors.Olive,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Lima bintang yang bisa diketuk (target sentuh 48dp). */
@Composable
private fun StarPicker(value: Int, onChange: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..5) {
            Box(
                Modifier
                    .size(48.dp)
                    .semantics {
                        contentDescription = if (i == 1) "1 bintang" else "$i bintang"
                        selected = i == value
                    }
                    .clickable(role = Role.RadioButton) { onChange(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (i <= value) "\u2605" else "\u2606",
                    fontSize = 32.sp,
                    color = if (i <= value) BnbColors.Orange else BnbColors.Muted.copy(alpha = 0.6f),
                )
            }
        }
    }
}
