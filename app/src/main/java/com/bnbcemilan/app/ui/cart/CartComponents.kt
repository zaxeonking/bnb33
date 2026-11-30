package com.bnbcemilan.app.ui.cart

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

private val FieldShape = RoundedCornerShape(12.dp)

internal fun fieldBorder(isError: Boolean, active: Boolean): Color = when {
    isError -> ErrorRed
    active -> BnbColors.Orange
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
    if (text != null) {
        Text(text, fontSize = 12.5.sp, color = ErrorRed, modifier = modifier.padding(top = 5.dp))
    }
}

/** Kolom teks bergaya web: putih, garis 1,5dp, oranye saat fokus, merah saat salah. */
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
) {
    var focused by remember { mutableStateOf(false) }
    val base = if (focusRequester != null) modifier.focusRequester(focusRequester) else modifier
    BasicTextField(
        value = value,
        onValueChange = { if (it.length <= maxLength) onValueChange(it) },
        modifier = base
            .fillMaxWidth()
            .onFocusChanged {
                focused = it.isFocused
                onFocusChange(it.isFocused)
            },
        textStyle = TextStyle(color = BnbColors.Dark, fontSize = 15.sp, lineHeight = 21.sp),
        cursorBrush = SolidColor(BnbColors.Orange),
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .background(BnbColors.White, FieldShape)
                    .border(1.5.dp, fieldBorder(isError, focused), FieldShape)
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, color = BnbColors.Muted.copy(alpha = 0.7f), fontSize = 15.sp)
                }
                inner()
            }
        },
    )
}

/** Pilihan 2 kolom bergaya `.seg .opt` (terpilih: garis & latar oranye muda). */
@Composable
internal fun SegOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .background(if (selected) Color(0xFFFFF8EC) else BnbColors.White, FieldShape)
            .border(1.5.dp, if (selected) BnbColors.Orange else BnbColors.Line, FieldShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = BnbColors.Dark, textAlign = TextAlign.Center)
    }
}

/** Tombol sekunder (putih bergaris). */
@Composable
internal fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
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
        Text(text, color = BnbColors.Dark, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center)
    }
}

/** Kotak kerangka (shimmer berupa denyut transparansi; dimatikan bila animasi sistem mati). */
@Composable
internal fun Skel(modifier: Modifier = Modifier, height: Dp, widthFraction: Float = 1f, radius: Dp = 10.dp) {
    val reduced = rememberReducedMotion()
    val alpha = if (reduced) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "skel")
        val a by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
            label = "skelAlpha",
        )
        a
    }
    Box(
        modifier
            .fillMaxWidth(widthFraction)
            .heightIn(min = height, max = height)
            .alpha(alpha)
            .background(Color(0xFFEAE4D8), RoundedCornerShape(radius)),
    )
}

/** Baris "label ... nilai" untuk ringkasan. */
@Composable
internal fun SummaryCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .background(BnbColors.White, RoundedCornerShape(14.dp))
            .border(1.dp, BnbColors.Line, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) { content() }
}
