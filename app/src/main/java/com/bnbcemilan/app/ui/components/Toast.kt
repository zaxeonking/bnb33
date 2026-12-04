package com.bnbcemilan.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class ToastKind { SUCCESS, INFO }

/** Isi spanduk: judul tebal + keterangan opsional. */
@Stable
data class ToastContent(val kind: ToastKind, val title: String, val body: String?) {
    companion object {
        private val ADDED = Regex("^(.*?)(?: (×\\d+))? ditambahkan ✓$")

        /** True bila [text] adalah pesan "<nama> [×n] ditambahkan ✓" (berhasil masuk keranjang). */
        fun isAddedToCart(text: String): Boolean = ADDED.matches(text)

        /** Pesan "<nama> [×n] ditambahkan ✓" jadi judul "Masuk keranjang" + nama menu; pesan lain apa adanya. */
        fun from(text: String, kind: ToastKind?): ToastContent {
            ADDED.find(text)?.let { m ->
                val name = m.groupValues[1]
                val qty = m.groupValues[2]
                val body = if (qty.isNotEmpty()) "$name  $qty" else name
                return ToastContent(ToastKind.SUCCESS, "Berhasil ditambahkan", body)
            }
            val k = kind ?: if (text.trimEnd().endsWith("✓")) ToastKind.SUCCESS else ToastKind.INFO
            return ToastContent(k, text.trimEnd().removeSuffix("✓").trimEnd(), null)
        }
    }
}

/** Spanduk notifikasi gaya Android (turun dari atas layar, 2,2 dtk). Pesan baru menggantikan yang lama. */
@Stable
class ToastState {
    var message by mutableStateOf<String?>(null)
        private set
    var kind by mutableStateOf<ToastKind?>(null)
        private set
    var serial by mutableStateOf(0L)
        private set
    var durationMs by mutableStateOf(2200L)
        private set

    /** Aksi saat spanduk diketuk (mis. buka Keranjang). Null = ketuk hanya menutup spanduk. */
    var onClick by mutableStateOf<(() -> Unit)?>(null)
        private set

    fun show(text: String, ms: Long = 2200L, kind: ToastKind? = null, onClick: (() -> Unit)? = null) {
        message = text
        this.kind = kind
        this.onClick = onClick
        durationMs = ms
        serial++
    }

    fun hide() {
        message = null
    }
}

@Composable
fun ToastHost(state: ToastState, modifier: Modifier = Modifier) {
    LaunchedEffect(state.serial) {
        if (state.message != null) {
            delay(state.durationMs)
            state.hide()
        }
    }
    // Isi terakhir dipertahankan selama animasi keluar.
    val last = remember { mutableStateOf(ToastContent(ToastKind.INFO, "", null)) }
    state.message?.let { last.value = ToastContent.from(it, state.kind) }
    val content = last.value

    // Ikon "pop" tiap pesan baru.
    val pop = remember { Animatable(1f) }
    LaunchedEffect(state.serial) {
        pop.snapTo(0.3f)
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }

    // Geser ke atas untuk menutup, seperti heads-up notification Android.
    val scope = rememberCoroutineScope()
    val dragY = remember { Animatable(0f) }
    val dismissPx = with(LocalDensity.current) { 28.dp.toPx() }
    LaunchedEffect(state.serial) { dragY.snapTo(0f) }

    AnimatedVisibility(
        visible = state.message != null,
        enter = fadeIn(tween(180)) + slideInVertically(tween(320, easing = FastOutSlowInEasing)) { -it - 40 },
        exit = fadeOut(tween(200)) + slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { -it - 40 },
        modifier = modifier,
    ) {
        val shape = RoundedCornerShape(20.dp)
        val success = content.kind == ToastKind.SUCCESS
        val accent = if (success) BnbColors.Olive else BnbColors.Orange
        Row(
            modifier = Modifier
                .offset { IntOffset(0, dragY.value.roundToInt()) }
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .shadow(14.dp, shape, ambientColor = Color(0x33000000), spotColor = Color(0x55000000))
                .background(BnbColors.White, shape)
                .border(1.dp, BnbColors.Line.copy(alpha = 0.8f), shape)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, delta ->
                            change.consume()
                            scope.launch { dragY.snapTo((dragY.value + delta).coerceAtMost(0f)) }
                        },
                        onDragEnd = {
                            scope.launch {
                                if (dragY.value < -dismissPx) state.hide() else dragY.animateTo(0f, spring())
                            }
                        },
                        onDragCancel = { scope.launch { dragY.animateTo(0f, spring()) } },
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    // Tutup spanduk lalu jalankan aksinya (bila ada), mis. langsung ke Keranjang.
                    onClick = {
                        val action = state.onClick
                        state.hide()
                        action?.invoke()
                    },
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .scale(pop.value)
                    .background(accent.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(28.dp).background(accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (success) {
                        Icon(BnbIcons.Check, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(17.dp))
                    } else {
                        Text("!", color = BnbColors.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    content.title,
                    color = BnbColors.Dark,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = if (content.body == null) 3 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                content.body?.let {
                    Text(
                        it,
                        color = BnbColors.Muted,
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // Panah kecil sebagai petunjuk bahwa spanduk bisa diketuk.
            if (state.onClick != null) {
                Icon(BnbIcons.Chevron, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
        }
    }
}
