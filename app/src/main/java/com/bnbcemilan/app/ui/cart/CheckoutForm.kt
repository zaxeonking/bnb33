package com.bnbcemilan.app.ui.cart

import com.bnbcemilan.app.ui.icons.BnbIcons
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Box
import com.bnbcemilan.app.ui.components.ScrollToTopButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.core.Money
import com.bnbcemilan.app.domain.Checkout
import com.bnbcemilan.app.domain.Kelas
import com.bnbcemilan.app.domain.PayMethod
import com.bnbcemilan.app.domain.PickupMethod
import com.bnbcemilan.app.domain.model.CartLine
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.delay

/** Form "Detail Pesanan": nama, kelas (keypad sendiri), pengambilan, catatan, pembayaran, ringkasan. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CheckoutForm(
    checkout: CheckoutState,
    lines: List<CartLine>,
    total: Long,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    val nameFocus = remember { FocusRequester() }
    val nameRequester = remember { BringIntoViewRequester() }
    val kelasRequester = remember { BringIntoViewRequester() }
    val paymentRequester = remember { BringIntoViewRequester() }
    val cashRequester = remember { BringIntoViewRequester() }
    val proofRequester = remember { BringIntoViewRequester() }

    // Validasi gagal: gulir ke kolom pertama yang salah (nama juga difokuskan; kelas membuka keypad seperti web).
    val request = checkout.scrollRequest
    LaunchedEffect(request) {
        if (request == null) return@LaunchedEffect
        when (request.target) {
            ScrollTarget.NAME -> {
                nameRequester.bringIntoView()
                try { nameFocus.requestFocus() } catch (e: Exception) { /* belum terpasang */ }
            }
            ScrollTarget.KELAS -> {
                focusManager.clearFocus()
                keyboard?.hide()
                checkout.openKeypad()
                kelasRequester.bringIntoView()
            }
            ScrollTarget.PAYMENT -> paymentRequester.bringIntoView()
            ScrollTarget.CASH -> cashRequester.bringIntoView()
            ScrollTarget.PROOF -> proofRequester.bringIntoView()
        }
        checkout.consumeScrollRequest()
    }

    // Keypad terbuka: pastikan kolom Kelas tetap terlihat di atasnya.
    LaunchedEffect(checkout.keypadOpen) {
        if (checkout.keypadOpen) {
            delay(120)
            kelasRequester.bringIntoView()
        }
    }

    // Total berubah (katalog diperbarui): pilihan pecahan lama tak berlaku lagi.
    LaunchedEffect(total) { checkout.syncCashChoice(total) }

    val formScroll = rememberScrollState()
    val topScope = androidx.compose.runtime.rememberCoroutineScope()
    val showTop by remember { androidx.compose.runtime.derivedStateOf { formScroll.value > 600 } }
    Box(modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(formScroll, flingBehavior = com.bnbcemilan.app.ui.components.rememberLenisFling()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.wrapWidth(520.dp).padding(top = 6.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {

            // Informasi pemesan: nama + kelas (keypad sendiri)
            Column {
                SectionTitle("Informasi Pemesan")
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.bringIntoViewRequester(nameRequester)) {
                        BnbTextField(
                            value = checkout.name,
                            onValueChange = { checkout.name = it },
                            placeholder = "Nama kamu",
                            maxLength = Checkout.MAX_NAME,
                            isError = checkout.nameError,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, keyboardType = KeyboardType.Text),
                            focusRequester = nameFocus,
                            onFocusChange = { if (it) checkout.closeKeypad() },
                            label = "Nama Pemesan",
                            leadingIcon = BnbIcons.User,
                        )
                        FieldError(if (checkout.nameError) Checkout.ERR_NAME else null)
                    }
                    Column(Modifier.bringIntoViewRequester(kelasRequester)) {
                        KelasField(
                            value = checkout.kelas,
                            active = checkout.keypadOpen,
                            isError = checkout.kelasError != null,
                            onClick = {
                                focusManager.clearFocus()
                                keyboard?.hide()
                                checkout.openKeypad()
                            },
                        )
                        FieldError(checkout.kelasError)
                    }
                }
            }

            // Pengambilan
            Column {
                SectionTitle("Pengambilan")
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SegOption(
                        label = PickupMethod.SELF.label,
                        icon = BnbIcons.Bag,
                        selected = checkout.pickup == PickupMethod.SELF,
                        onClick = { checkout.pickup = PickupMethod.SELF; checkout.closeKeypad() },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    SegOption(
                        label = PickupMethod.DELIVERY.label,
                        icon = BnbIcons.Scooter,
                        selected = checkout.pickup == PickupMethod.DELIVERY,
                        onClick = { checkout.pickup = PickupMethod.DELIVERY; checkout.closeKeypad() },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }

            // Catatan
            Column {
                SectionTitle("Catatan Tambahan")
                BnbTextField(
                    value = checkout.note,
                    onValueChange = { checkout.note = it },
                    placeholder = "Contoh: tanpa sambal, lebih pedas, dll...",
                    maxLength = Checkout.MAX_NOTE,
                    singleLine = false,
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    onFocusChange = { if (it) checkout.closeKeypad() },
                )
            }

            // Metode pembayaran
            Column(Modifier.bringIntoViewRequester(paymentRequester)) {
                SectionTitle("Metode Pembayaran")
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SegOption(
                        label = "QRIS",
                        icon = BnbIcons.Qr,
                        selected = checkout.payMethod == PayMethod.QRIS,
                        onClick = { checkout.selectMethod(PayMethod.QRIS); checkout.closeKeypad() },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    SegOption(
                        label = "Cash",
                        icon = BnbIcons.Cash,
                        selected = checkout.payMethod == PayMethod.CASH,
                        onClick = { checkout.selectMethod(PayMethod.CASH); checkout.closeKeypad() },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                FieldError(if (checkout.methodError) Checkout.ERR_METHOD else null)
            }

            PaymentPanel(
                checkout = checkout,
                total = total,
                cashRequester = cashRequester,
                proofRequester = proofRequester,
            )

            // Ringkasan
            Column {
              SectionTitle("Ringkasan Pesanan")
              SummaryCard {
                lines.forEach { l ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val variant = if (l.variantLabel.isNotEmpty()) " (${l.variantLabel})" else ""
                        Text("${l.qty}\u00D7 ${l.name}$variant", fontSize = 13.5.sp, color = BnbColors.Dark, modifier = Modifier.weight(1f))
                        Text(Money.formatRp(l.subtotal), fontSize = 13.5.sp, color = BnbColors.Dark)
                    }
                }
              }
            }
        }
    }
    // Di atas kaki (total + tombol Pesan), bukan di atas tab bar: di Checkout kakinya sudah di atas tab bar.
    ScrollToTopButton(
        visible = showTop,
        onClick = { topScope.launch { formScroll.animateScrollTo(0) } },
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
    )
    }
}

/** Kolom Kelas: tampak seperti input (ikon + label kecil + panah), tetapi hanya membuka keypad kelas. */
@Composable
internal fun KelasField(value: String, active: Boolean, isError: Boolean, onClick: () -> Unit) {
    FieldFrame(
        isError = isError,
        active = active,
        modifier = Modifier.clickable(role = Role.Button, onClickLabel = "Buka keyboard kelas", onClick = onClick),
        label = "Kelas",
        leadingIcon = BnbIcons.BookOpen,
        trailingIcon = BnbIcons.ChevronDown,
    ) {
        if (value.isEmpty()) {
            Text("Contoh: X-E4", color = BnbColors.Muted.copy(alpha = 0.7f), fontSize = 15.sp)
        } else {
            Text(value, color = BnbColors.Dark, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
