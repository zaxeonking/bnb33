package com.bnbcemilan.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlinx.coroutines.delay

/** Toast gaya web (kapsul gelap di atas tab bar, 1,8 dtk). Pesan baru menggantikan yang lama. */
@Stable
class ToastState {
    var message by mutableStateOf<String?>(null)
        private set
    var serial by mutableStateOf(0L)
        private set
    var durationMs by mutableStateOf(1800L)
        private set

    fun show(text: String, ms: Long = 1800L) {
        message = text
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
    // Teks terakhir dipertahankan selama animasi keluar.
    val last = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    state.message?.let { last.value = it }
    AnimatedVisibility(
        visible = state.message != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Text(
            text = last.value,
            color = BnbColors.White,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(max = 440.dp)
                .padding(horizontal = 16.dp)
                .background(BnbColors.Dark, RoundedCornerShape(999.dp))
                .padding(horizontal = 18.dp, vertical = 11.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
