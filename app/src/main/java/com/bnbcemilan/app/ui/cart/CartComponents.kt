package com.bnbcemilan.app.ui.cart

import androidx.compose.foundation.layout.ime
import androidx.compose.ui.layout.onSizeChanged

import androidx.compose.foundation.relocation.bringIntoViewRequester

import com.bnbcemilan.app.ui.components.pressScale

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.ui.components.rememberReducedMotion
import com.bnbcemilan.app.ui.theme.BnbColors

/** Merah galat (sama dengan #B3261E di web). */
internal val ErrorRed = Color(0xFFB3261E)

private val FieldShape = RoundedCornerShape(18.dp)

internal fun fieldBorder(isError: Boolean, active: Boolean): Color = when {
    isError -> ErrorRed
    active -> BnbColors.Olive
    else -> BnbColors.Line
}

/** Label kolom (13sp semibold). */
@Composable
internal fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = BnbColors.Dark,
        modifier = modifier.padding(bottom = 6.dp),
    )
}

@Composable
internal fun FieldError(text: String?, modifier: Modifier = Modifier) {
    // Pesan salah membuka/menutup halus; teks terakhir dipertahankan selama animasi tutup.
    val last = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(text) }
    if (text != null) last.value = text
    androidx.compose.animation.AnimatedVisibility(
        visible = text != null,
        enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(220)) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)),
        exit = androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(200)) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)),
    ) {
        Text(last.value ?: "", fontSize = 12.5.sp, color = ErrorRed, modifier = modifier.padding(top = 5.dp))
    }
}

/** Kolom teks bergaya web: putih, garis 1,5dp, oranye saat fokus, merah saat salah. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun BnbTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    maxLength: Int,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    focusRequester: FocusRequester? = null,
    onFocusChange: (Boolean) -> Unit = {},
    label: String? = null,
    leadingIcon: ImageVector? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val base = if (focusRequester != null) modifier.focusRequester(focusRequester) else modifier
    // Kolom yang sedang diketik selalu di atas keyboard: tiap kali tinggi keyboard berubah (termasuk selama
    // animasi naiknya) atau kolom mendapat fokus, kolom + ruang 24 dp di bawahnya digulir masuk ke layar.
    // Wadah gulirnya harus memakai imePadding() supaya ruang di belakang keyboard tidak dihitung terlihat.
    val bringer = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    var fieldSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val imeBottom = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(density)
    androidx.compose.runtime.LaunchedEffect(focused, imeBottom) {
        if (focused && fieldSize.height > 0) {
            val margin = with(density) { 24.dp.toPx() }
            bringer.bringIntoView(
                androidx.compose.ui.geometry.Rect(0f, 0f, fieldSize.width.toFloat(), fieldSize.height + margin)
            )
        }
    }
    BasicTextField(
        value = value,
        onValueChange = { if (it.length <= maxLength) onValueChange(it) },
        modifier = base
            .fillMaxWidth()
            .bringIntoViewRequester(bringer)
            .onSizeChanged { fieldSize = it }
            .onFocusChanged {
                focused = it.isFocused
                onFocusChange(it.isFocused)
            },
        textStyle = TextStyle(fontFamily = com.bnbcemilan.app.ui.theme.BnbFontFamily, color = BnbColors.Dark, fontSize = 15.sp, lineHeight = 21.sp),
        cursorBrush = SolidColor(BnbColors.Olive),
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        decorationBox = { inner ->
            FieldFrame(isError = isError, active = focused, label = label, leadingIcon = leadingIcon, minHeight = if (label != null) 60.dp else 52.dp) {
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(placeholder, color = BnbColors.Muted.copy(alpha = 0.7f), fontSize = 15.sp)
                    }
                    inner()
                }
            }
        },
    )
}

/** Bingkai kolom bergaya kartu: ikon garis di kiri, label kecil di atas isi, opsional ikon di kanan. */
@Composable
internal fun FieldFrame(
    isError: Boolean,
    active: Boolean,
    modifier: Modifier = Modifier,
    label: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    minHeight: Dp = 60.dp,
    content: @Composable () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .shadow(1.dp, FieldShape, clip = false, ambientColor = Color(0x142D2D2D), spotColor = Color(0x142D2D2D))
            .background(BnbColors.White, FieldShape)
            .border(if (isError || active) 1.5.dp else 1.dp, androidx.compose.animation.animateColorAsState(fieldBorder(isError, active), androidx.compose.animation.core.tween(220), label = "fieldBorder").value, FieldShape)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = BnbColors.OliveDeep, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            if (label != null) {
                Text(label, fontSize = 11.5.sp, color = BnbColors.Muted, modifier = Modifier.padding(bottom = 1.dp))
            }
            content()
        }
        if (trailingIcon != null) {
            Icon(trailingIcon, contentDescription = null, tint = BnbColors.Dark, modifier = Modifier.size(20.dp))
        }
    }
}

/** Judul bagian (tebal, 17sp) seperti "Informasi Pemesan". */
@Composable
internal fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.Dark,
        modifier = modifier.padding(bottom = 10.dp),
    )
}

/** Tombol utama hijau zaitun (gradasi tipis, sudut bulat, bayangan lembut), ikon garis opsional di kiri. */
@Composable
internal fun OliveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 54.dp)
            .alpha(if (enabled) 1f else 0.6f)
            .shadow(5.dp, shape, clip = false, ambientColor = Color(0x40435524), spotColor = Color(0x40435524))
            .background(Brush.verticalGradient(listOf(BnbColors.Olive, BnbColors.OliveDeep)), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(20.dp))
            }
            Text(text, color = BnbColors.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
        }
    }
}

/** Pilihan 2 kolom bergaya `.seg .opt` (terpilih: garis & latar oranye muda). */
@Composable
internal fun SegOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .pressScale(0.97f)
            .background(androidx.compose.animation.animateColorAsState(if (selected) Color(0xFFE9F0D8) else BnbColors.White, androidx.compose.animation.core.tween(220), label = "segBg").value, FieldShape)
            .border(if (selected) 1.5.dp else 1.dp, androidx.compose.animation.animateColorAsState(if (selected) BnbColors.Olive else BnbColors.Line, androidx.compose.animation.core.tween(220), label = "segLine").value, FieldShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = androidx.compose.animation.animateColorAsState(if (selected) BnbColors.OliveDeep else BnbColors.Muted, androidx.compose.animation.core.tween(220), label = "segIcon").value, modifier = Modifier.size(22.dp))
            }
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (selected) BnbColors.OliveDeep else BnbColors.Dark, textAlign = TextAlign.Center)
        }
    }
}

/** Tombol sekunder (putih bergaris). */
@Composable
internal fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .background(BnbColors.White, RoundedCornerShape(14.dp))
            .border(1.5.dp, BnbColors.Line, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = BnbColors.Dark, modifier = Modifier.size(18.dp))
            }
            Text(text, color = BnbColors.Dark, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center)
        }
    }
}

/** Baris "label ... nilai" untuk ringkasan. */
@Composable
internal fun SummaryCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(BnbColors.White, RoundedCornerShape(18.dp))
            .border(1.dp, BnbColors.Line, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) { content() }
}
