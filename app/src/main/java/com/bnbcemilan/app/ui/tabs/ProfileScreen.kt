package com.bnbcemilan.app.ui.tabs

import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding

import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.core.Money
import com.bnbcemilan.app.core.TimeText
import com.bnbcemilan.app.data.store.StoredOrder
import com.bnbcemilan.app.data.store.UserProfile
import com.bnbcemilan.app.domain.Checkout
import com.bnbcemilan.app.domain.Kelas
import com.bnbcemilan.app.domain.StageRules
import com.bnbcemilan.app.ui.cart.BnbTextField
import com.bnbcemilan.app.ui.cart.FieldError
import com.bnbcemilan.app.ui.cart.KelasField
import com.bnbcemilan.app.ui.cart.KelasKeypad
import com.bnbcemilan.app.ui.components.BnbButton
import com.bnbcemilan.app.ui.components.TitleBridge
import com.bnbcemilan.app.ui.components.insetSurface
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.home.HomePanel
import com.bnbcemilan.app.ui.home.InfoHubButtons
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.components.popIn
import com.bnbcemilan.app.ui.components.staggerIn
import com.bnbcemilan.app.ui.orders.StageChip
import com.bnbcemilan.app.ui.theme.BnbColors

/** Banyaknya pesanan di riwayat mini (rincian lengkap ada di tab Pesanan). */
private const val MINI_HISTORY = 5

/**
 * Halaman Profil: bingkai profil (hiasan, tidak bisa diubah/diketuk), nama & kelas bawaan yang
 * disimpan di perangkat dan mengisi form checkout otomatis (di checkout tetap bisa diganti),
 * serta riwayat pesanan singkat.
 */
@Composable
fun ProfileScreen(
    profile: UserProfile,
    orders: List<StoredOrder>,
    keypadOpen: Boolean,
    onKeypadOpenChange: (Boolean) -> Unit,
    onSave: (name: String, kelas: String) -> Unit,
    onSeeAllOrders: () -> Unit,
    onClearHistory: suspend () -> Unit = {},
    onOpenInfo: (HomePanel) -> Unit,
    bottomSpace: Dp,
    modifier: Modifier = Modifier,
) {
    var nameDraft by rememberSaveable(profile.name) { mutableStateOf(profile.name) }
    var kelasDraft by rememberSaveable(profile.kelas) { mutableStateOf(profile.kelas) }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    // Galat kelas baru tampil setelah keypad ditutup (sama dengan form checkout).
    val kelasError = if (!keypadOpen && kelasDraft.isNotEmpty()) Kelas.errorFor(kelasDraft) else null
    val kelasOk = kelasDraft.isEmpty() || Kelas.isValid(kelasDraft)
    val changed = nameDraft.trim() != profile.name || kelasDraft != profile.kelas
    val canSave = changed && kelasOk

    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    val clearScope = androidx.compose.runtime.rememberCoroutineScope()
    val activeCount = orders.count { StageRules.isActive(it.stage, it.createdAt, System.currentTimeMillis()) }

    if (confirmClear && orders.isNotEmpty()) {
        com.bnbcemilan.app.ui.components.BnbDialog(
            title = "Hapus riwayat pesanan?",
            icon = com.bnbcemilan.app.ui.icons.BnbIcons.Trash,
            accent = Color(0xFFB3261E),
            busy = clearing,
            confirmText = if (clearing) "Menghapus\u2026" else "Ya, Hapus",
            onConfirm = {
                if (!clearing) {
                    clearing = true
                    clearScope.launch {
                        try {
                            onClearHistory()
                        } finally {
                            clearing = false
                            confirmClear = false
                        }
                    }
                }
            },
            dismissText = "Batal",
            onDismiss = { confirmClear = false },
        ) {
            com.bnbcemilan.app.ui.components.BnbDialogText("${orders.size} pesanan di perangkat ini akan dihapus.", strong = true)
            if (activeCount > 0) {
                com.bnbcemilan.app.ui.components.BnbDialogText("Ada $activeCount pesanan yang masih berjalan. Statusnya tidak akan dipantau lagi di app ini.")
            }
            com.bnbcemilan.app.ui.components.BnbDialogText("Pesanan di penjual tidak ikut terhapus. Tindakan ini tidak bisa dibatalkan.")
        }
    }

    BackHandler(enabled = keypadOpen) { onKeypadOpenChange(false) }
    // Keyboard terbuka: tab bar disembunyikan AppRoot, jadi ruang bawah untuknya tak perlu.
    val imeOpen = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
    val profileScroll = rememberScrollState()
    com.bnbcemilan.app.ui.components.ResetOnTabLeave { profileScroll.scrollTo(0) }

    Box(modifier.fillMaxSize()) {
        // imePadding: area gulir menyusut setinggi keyboard, jadi kolom yang diketik bisa digulir ke atasnya.
        Column(Modifier.fillMaxSize().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            // Pita olive berjudul, sama dengan Beranda/Menu/Keranjang/Pesanan.
            TitleBridge("Profile")
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(profileScroll, flingBehavior = com.bnbcemilan.app.ui.components.rememberLenisFling()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                run {
                    Column(
                        Modifier
                            .wrapWidth(520.dp)
                            .padding(top = 20.dp, bottom = if (keypadOpen) 320.dp else if (imeOpen) 16.dp else bottomSpace + 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        ProfileAvatar(
                            name = profile.name,
                            kelas = profile.kelas,
                            // Paralaks: avatar naik lebih lambat dari isi dan memudar saat digulir.
                            modifier = Modifier.graphicsLayer {
                                translationY = profileScroll.value * 0.45f
                                alpha = (1f - profileScroll.value / 520f).coerceIn(0f, 1f)
                            },
                        )

                        ProfileCard(1) {
                            Text("Data Diri", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.Dark)
                            Spacer(Modifier.height(12.dp))
                            BnbTextField(
                                value = nameDraft,
                                onValueChange = { nameDraft = it },
                                placeholder = "Nama kamu",
                                maxLength = Checkout.MAX_NAME,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    keyboardType = KeyboardType.Text,
                                ),
                                onFocusChange = { if (it) onKeypadOpenChange(false) },
                                label = "Nama",
                                leadingIcon = BnbIcons.User,
                            )
                            Spacer(Modifier.height(10.dp))
                            KelasField(
                                value = kelasDraft,
                                active = keypadOpen,
                                isError = kelasError != null,
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboard?.hide()
                                    onKeypadOpenChange(true)
                                },
                            )
                            FieldError(kelasError)
                            Spacer(Modifier.height(14.dp))
                            BnbButton(
                                text = "Simpan",
                                onClick = {
                                    val n = nameDraft.trim()
                                    nameDraft = n
                                    focusManager.clearFocus()
                                    onKeypadOpenChange(false)
                                    onSave(n, kelasDraft)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = canSave,
                                color = BnbColors.Olive,
                            )
                        }

                        MiniHistory(orders = orders, onSeeAll = onSeeAllOrders, onClear = { confirmClear = true })

                        // Tombol info (Kontak Admin, Cara Pesan, Sosial Media, Tim Pengembang).
                        InfoHubButtons(onOpen = onOpenInfo)
                    }
                }
            }
        }

        // Keypad kelas (bukan keyboard sistem): menutup tab bar selama terbuka.
        if (keypadOpen) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(BnbColors.White)
                    .navigationBarsPadding(),
            ) {
                KelasKeypad(
                    current = kelasDraft,
                    onKey = { kelasDraft = Kelas.press(kelasDraft, it) },
                    onDelete = { kelasDraft = Kelas.delete(kelasDraft) },
                    onDone = { onKeypadOpenChange(false) },
                )
            }
        }
    }
}

/** Bingkai profil: lingkaran cekung berisi inisial (atau ikon bila nama kosong). Hanya hiasan, tidak bisa diketuk. */
@Composable
private fun ProfileAvatar(name: String, kelas: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier
                .popIn()
                .size(96.dp)
                .insetSurface(CircleShape, BnbColors.Cream, borderWidth = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            val initial = name.trim().firstOrNull()?.uppercaseChar()
            if (initial != null) {
                Text(initial.toString(), fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.OliveDeep)
            } else {
                Icon(BnbIcons.User, contentDescription = null, tint = BnbColors.Olive, modifier = Modifier.size(46.dp))
            }
        }
        Text(
            name.trim().ifEmpty { "Sobat Cemilan" },
            fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.Dark,
            textAlign = TextAlign.Center, maxLines = 1,
        )
        if (kelas.isNotEmpty()) {
            Text(kelas, fontSize = 13.5.sp, color = BnbColors.Muted, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Riwayat singkat: nomor, waktu, total, dan status saja. Rincian lengkap ada di tab Pesanan. */
@Composable
private fun MiniHistory(orders: List<StoredOrder>, onSeeAll: () -> Unit, onClear: () -> Unit) {
    ProfileCard(2) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Riwayat", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.Dark,
                modifier = Modifier.weight(1f),
            )
            if (orders.isNotEmpty()) {
                Text(
                    "Lihat semua",
                    fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = BnbColors.Orange,
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onSeeAll)
                        .padding(vertical = 6.dp),
                )
            }
        }
        if (orders.isEmpty()) {
            Text(
                "Belum ada riwayat pesanan.",
                fontSize = 14.sp, color = BnbColors.Muted,
                modifier = Modifier.padding(top = 6.dp),
            )
        } else {
            val shown = orders.take(MINI_HISTORY)
            shown.forEachIndexed { i, order ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(BnbColors.Line.copy(alpha = 0.8f)))
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(StageRules.shortId(order.id), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.OliveDeep)
                        Text(TimeText.dateTime(order.createdAt), fontSize = 12.sp, color = BnbColors.Muted)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(Money.formatRp(order.total), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark)
                        StageChip(order)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(BnbColors.Line.copy(alpha = 0.8f)))
            Text(
                "Hapus Riwayat Pesanan",
                fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFB3261E),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
                    .clickable(role = Role.Button, onClick = onClear)
                    .padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun ProfileCard(index: Int = 1, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .staggerIn(index)
            .fillMaxWidth()
            .background(BnbColors.White, shape)
            .border(1.dp, BnbColors.Line.copy(alpha = 0.7f), shape)
            .padding(16.dp),
        content = content,
    )
}
