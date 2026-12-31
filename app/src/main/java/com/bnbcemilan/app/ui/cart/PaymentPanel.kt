package com.bnbcemilan.app.ui.cart

import com.bnbcemilan.app.ui.components.pressScale
import androidx.compose.animation.togetherWith

import androidx.compose.material3.Icon
import com.bnbcemilan.app.ui.icons.BnbIcons
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.bnbcemilan.app.R
import com.bnbcemilan.app.core.Money
import com.bnbcemilan.app.data.QrisSaver
import com.bnbcemilan.app.domain.Checkout
import com.bnbcemilan.app.domain.PayMethod
import com.bnbcemilan.app.domain.Payment
import com.bnbcemilan.app.domain.model.CartLine
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BoxShape = RoundedCornerShape(18.dp)

@Composable
private fun PayBox(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(BnbColors.White, BoxShape)
            .border(1.dp, BnbColors.Line, BoxShape)
            .padding(12.dp),
    ) { content() }
}

/** Panel di bawah pilihan metode: QRIS (gambar + unggah bukti) atau Cash (pas / kembali). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PaymentPanel(
    checkout: CheckoutState,
    lines: List<CartLine>,
    total: Long,
    cashRequester: BringIntoViewRequester,
    proofRequester: BringIntoViewRequester,
    modifier: Modifier = Modifier,
) {
    // Ganti QRIS <-> Cash: panel lama memudar keluar, yang baru memudar masuk, tinggi menyesuaikan halus.
    androidx.compose.animation.AnimatedContent(
        targetState = checkout.payMethod,
        transitionSpec = {
            (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(260, delayMillis = 60)) togetherWith
                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160))) using
                androidx.compose.animation.SizeTransform(clip = false)
        },
        label = "payMethod",
    ) { method ->
        when (method) {
            PayMethod.QRIS -> QrisPanel(checkout, lines, total, proofRequester, modifier)
            PayMethod.CASH -> CashPanel(checkout, total, cashRequester, modifier)
            null -> androidx.compose.foundation.layout.Spacer(Modifier)
        }
    }
}

// ---------------------------------------------------------------------------------------- QRIS

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QrisPanel(
    checkout: CheckoutState,
    lines: List<CartLine>,
    total: Long,
    proofRequester: BringIntoViewRequester,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) checkout.pickProof(uri)
    }
    val key = checkout.qrisKey(lines)
    LaunchedEffect(key) { checkout.ensureQris(lines) }
    // Hanya tampilkan hasil yang cocok dengan isi keranjang sekarang.
    val status = checkout.qris?.takeIf { it.key == key }?.status ?: QrisStatus.Loading
    val dynamic = (status as? QrisStatus.Ready)?.bitmap
    val save: () -> Unit = {
        scope.launch {
            val ok = if (dynamic != null) QrisSaver.save(context, dynamic, total) else QrisSaver.save(context, R.drawable.qris)
            checkout.showMessage(if (ok) "Gambar QRIS tersimpan di galeri." else "Gambar QRIS gagal disimpan.", 3000L)
        }
    }
    // Android 9 ke bawah butuh izin tulis penyimpanan; Android 10+ tidak.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) save() else checkout.showMessage("Izin penyimpanan ditolak. Gambar QRIS tidak disimpan.", 3500L)
    }
    val onSave: () -> Unit = {
        val needsPermission = QrisSaver.needsLegacyPermission() &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else save()
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PayBox {
            Text("Nominal yang harus dibayar", fontSize = 13.sp, color = BnbColors.Muted)
            Text(Money.formatRp(total), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.OliveDeep)
            Spacer(Modifier.height(10.dp))
            val imageModifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .clip(RoundedCornerShape(10.dp))
            val description = "QRIS BnB Cemilan ${Money.formatRp(total)}"
            when (status) {
                is QrisStatus.Ready -> {
                    val image = remember(status) { status.bitmap.asImageBitmap() }
                    Image(bitmap = image, contentDescription = description, contentScale = ContentScale.Fit, modifier = imageModifier)
                }
                QrisStatus.Failed -> Image(
                    painter = painterResource(R.drawable.qris),
                    contentDescription = description,
                    contentScale = ContentScale.Fit,
                    modifier = imageModifier,
                )
                else -> Box(Modifier.fillMaxWidth().height(260.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (status is QrisStatus.Blocked) status.message else "Membuat QRIS\u2026",
                        fontSize = 13.5.sp, lineHeight = 19.sp, color = BnbColors.Muted, textAlign = TextAlign.Center,
                    )
                }
            }
            if (status is QrisStatus.Ready || status == QrisStatus.Failed) {
                Text(
                    "Simpan gambar QRIS",
                    color = BnbColors.Olive,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .defaultMinSize(minHeight = 44.dp)
                        .clickable(role = Role.Button, onClick = onSave)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                )
            }
            Text(
                buildAnnotatedString {
                    val amount = Money.formatRp(total)
                    val bold = SpanStyle(fontWeight = FontWeight.Bold)
                    when (status) {
                        is QrisStatus.Ready -> {
                            append("Scan QRIS ini, nominal ")
                            withStyle(bold) { append(amount) }
                            append(" terisi otomatis. Setelah bayar, unggah bukti di bawah.")
                        }
                        QrisStatus.Failed -> {
                            append("Scan QRIS, ketik nominal ")
                            withStyle(bold) { append("tepat $amount") }
                            append(", lalu unggah bukti di bawah.")
                        }
                        else -> append("Tunggu QRIS muncul sebelum membayar.")
                    }
                    append(" Pembayaran akan dicek oleh admin.")
                },
                fontSize = 12.5.sp, lineHeight = 18.sp, color = BnbColors.Muted,
            )
        }

        PayBox(Modifier.bringIntoViewRequester(proofRequester)) {
            Row {
                Text("Bukti pembayaran", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = BnbColors.Dark)
                Text(" *", fontSize = 13.sp, color = ErrorRed)
            }
            Spacer(Modifier.height(8.dp))
            GhostButton(
                text = if (checkout.proof != null) "Ganti bukti pembayaran" else "Unggah bukti pembayaran",
                icon = BnbIcons.Camera,
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                enabled = !checkout.proofBusy,
                modifier = Modifier.fillMaxWidth(),
            )
            if (checkout.proofBusy) {
                Text("Memproses foto\u2026", fontSize = 13.sp, color = BnbColors.Muted, modifier = Modifier.padding(top = 8.dp))
            }
            val proof = checkout.proof
            if (proof != null && !checkout.proofBusy) {
                val bitmap = remember(proof) { proof.preview.asImageBitmap() }
                Row(
                    Modifier.padding(top = 10.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Bukti pembayaran",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, BnbColors.Line, RoundedCornerShape(10.dp)),
                    )
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(BnbIcons.Check, contentDescription = null, tint = BnbColors.OliveDeep, modifier = Modifier.size(16.dp))
                            Text("Bukti siap dikirim", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BnbColors.OliveDeep)
                        }
                        Text("${maxOf(1, Math.round(proof.bytes / 1024f))} KB", fontSize = 12.5.sp, color = BnbColors.Muted)
                    }
                    Text(
                        "Hapus",
                        color = ErrorRed, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .clickable(role = Role.Button) { checkout.clearProof() }
                            .padding(horizontal = 6.dp, vertical = 12.dp),
                    )
                }
            }
            FieldError(if (checkout.proofError) Checkout.ERR_PROOF else null)
        }
    }
}

// ---------------------------------------------------------------------------------------- Cash

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun CashPanel(
    checkout: CheckoutState,
    total: Long,
    cashRequester: BringIntoViewRequester,
    modifier: Modifier = Modifier,
) {
    PayBox(modifier.bringIntoViewRequester(cashRequester)) {
        FieldLabel("Cara membayar tunai")
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SegOption(
                label = "Uang Pas",
                icon = BnbIcons.Cash,
                selected = checkout.cashMode == Payment.CashMode.EXACT,
                onClick = { checkout.selectCashMode(Payment.CashMode.EXACT) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            SegOption(
                label = "Uang Kembali",
                icon = BnbIcons.Refresh,
                selected = checkout.cashMode == Payment.CashMode.CHANGE,
                onClick = { checkout.selectCashMode(Payment.CashMode.CHANGE) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        androidx.compose.animation.AnimatedContent(
            targetState = checkout.cashMode,
            transitionSpec = {
                (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(240, delayMillis = 60)) togetherWith
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140))) using
                    androidx.compose.animation.SizeTransform(clip = true)
            },
            label = "cashMode",
        ) { mode ->
            when (mode) {
                Payment.CashMode.EXACT -> Text(
                    "Siapkan uang pas ${Money.formatRp(total)}. Pembayaran dilakukan saat pesanan diterima.",
                    fontSize = 12.5.sp, lineHeight = 18.sp, color = BnbColors.OliveDeep,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Payment.CashMode.CHANGE -> ChangeDetail(checkout, total)
                null -> androidx.compose.foundation.layout.Spacer(Modifier)
            }
        }
        FieldError(checkout.cashError)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChangeDetail(checkout: CheckoutState, total: Long) {
    val quick = remember(total) { Payment.quickAmounts(total) }
    val customFocus = remember { FocusRequester() }
    var focusCustom by remember { mutableStateOf(false) }
    LaunchedEffect(focusCustom) {
        if (focusCustom) {
            delay(60)
            try { customFocus.requestFocus() } catch (e: Exception) { /* kolom belum terpasang */ }
            focusCustom = false
        }
    }

    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Uang yang akan Anda berikan", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            quick.forEach { amount ->
                PayChip(
                    label = Money.formatRp(amount),
                    selected = !checkout.cashCustomMode && checkout.cashChoice == amount,
                    onClick = { checkout.selectCashAmount(amount) },
                )
            }
            PayChip(
                label = "Nominal lain",
                selected = checkout.cashCustomMode,
                onClick = {
                    checkout.selectCashCustom()
                    focusCustom = true
                },
            )
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = checkout.cashCustomMode,
            enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(240)) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(240)),
            exit = androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(200)) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)),
        ) {
            BnbTextField(
                value = checkout.cashCustom,
                onValueChange = { checkout.updateCashCustom(it) },
                placeholder = "Contoh: 50000",
                maxLength = Checkout.MAX_CUSTOM_DIGITS,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                focusRequester = customFocus,
            )
        }
        CashCalc(checkout.cashReceived(), total)
        Text(
            "Kembalian dihitung otomatis dan akan dicatat untuk penjual.",
            fontSize = 12.5.sp, lineHeight = 18.sp, color = BnbColors.Muted,
        )
    }
}

@Composable
private fun CashCalc(received: Long?, total: Long) {
    if (received == null) return
    val r = Payment.cashCalc(total, Payment.CashMode.CHANGE, received)
    if (r.ok) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFFF3F6EC), RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFFD5DFC0), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CalcRow("Total pesanan", Money.formatRp(total), big = false)
            CalcRow("Uang diberikan", Money.formatRp(r.received), big = false)
            CalcRow("Kembalian", Money.formatRp(r.change), big = true)
        }
    } else {
        Text(
            r.error,
            color = ErrorRed, fontSize = 13.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFFCEDEB), RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFFF1C6C1), RoundedCornerShape(12.dp))
                .padding(12.dp),
        )
    }
}

@Composable
private fun CalcRow(label: String, value: String, big: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = if (big) 14.sp else 13.sp, color = if (big) BnbColors.Dark else BnbColors.Muted, fontWeight = if (big) FontWeight.Bold else FontWeight.Normal)
        Text(value, fontSize = if (big) 18.sp else 13.sp, color = if (big) BnbColors.OliveDeep else BnbColors.Dark, fontWeight = if (big) FontWeight.ExtraBold else FontWeight.SemiBold)
    }
}

@Composable
private fun PayChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        Modifier
            .defaultMinSize(minHeight = 40.dp)
            .pressScale(0.95f)
            .background(androidx.compose.animation.animateColorAsState(if (selected) Color(0xFFFFF8EC) else BnbColors.White, androidx.compose.animation.core.tween(220), label = "chipBg").value, shape)
            .border(1.5.dp, androidx.compose.animation.animateColorAsState(if (selected) BnbColors.Olive else BnbColors.Line, androidx.compose.animation.core.tween(220), label = "chipLine").value, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = BnbColors.Dark)
    }
}
