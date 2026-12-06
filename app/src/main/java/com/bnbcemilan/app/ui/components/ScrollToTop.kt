package com.bnbcemilan.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors

/**
 * Tombol bulat "kembali ke atas". Muncul (memudar + naik) saat [visible]; letakkan dengan
 * `Modifier.align(Alignment.BottomCenter).padding(bottom = ...)` di atas tab bar.
 */
@Composable
fun ScrollToTopButton(visible: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.8f) + slideInVertically(tween(220)) { it / 2 },
        exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.8f) + slideOutVertically(tween(160)) { it / 2 },
    ) {
        Box(
            Modifier
                .size(48.dp)
                .shadow(4.dp, CircleShape, ambientColor = Color(0x332D2D2D), spotColor = Color(0x332D2D2D))
                .background(BnbColors.Olive.copy(alpha = 0.6f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                .clickable(role = Role.Button, onClickLabel = "Kembali ke atas", onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                BnbIcons.Arrow,
                contentDescription = "Kembali ke atas",
                tint = Color.White,
                modifier = Modifier.size(22.dp).rotate(-90f),
            )
        }
    }
}
