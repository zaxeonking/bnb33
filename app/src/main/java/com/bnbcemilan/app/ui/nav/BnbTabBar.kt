package com.bnbcemilan.app.ui.nav

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.ui.components.CountBadge
import com.bnbcemilan.app.ui.components.rememberReducedMotion
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors

private val DockHeight = 64.dp

/** Tinggi bar + jarak bawah, dipakai layar untuk memberi ruang agar isi tidak tertutup. */
val TabBarSpace: Dp = DockHeight + 24.dp

private fun AppTab.icon(): ImageVector = when (this) {
    AppTab.HOME -> BnbIcons.Home
    AppTab.MENU -> BnbIcons.Menu
    AppTab.CART -> BnbIcons.Cart
    AppTab.ORDERS -> BnbIcons.Orders
}

/**
 * Tab bar "kaca" mengambang di bawah. Fase 4: versi statis (ketuk) dengan indikator yang
 * berpindah secara animasi. Blur sungguhan + geser mengikuti jari menyusul di Fase 9.
 */
@Composable
fun BnbTabBar(
    selected: AppTab,
    cartCount: Int,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = AppTab.entries
    val reduced = rememberReducedMotion()
    val shape = CircleShape
    // Label tab tidak ikut membesar di atas 1,3x supaya "KERANJANG" tetap muat.
    val base = LocalDensity.current
    val capped = Density(base.density, base.fontScale.coerceAtMost(1.3f))

    CompositionLocalProvider(LocalDensity provides capped) {
        Box(
            modifier = modifier
                .height(DockHeight)
                .shadow(14.dp, shape, ambientColor = Color(0x402D2D2D), spotColor = Color(0x402D2D2D))
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF2FFFDF8), Color(0xE8F8F5F0))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.7f), shape),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(6.dp)) {
                val itemWidth = maxWidth / tabs.size
                val index = tabs.indexOf(selected)
                val spec: AnimationSpec<Dp> =
                    if (reduced) snap() else spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
                val blobX by animateDpAsState(itemWidth * index, spec, label = "tabBlob")

                // Indikator aktif
                Box(
                    Modifier
                        .offset(x = blobX)
                        .width(itemWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(BnbColors.Olive.copy(alpha = 0.24f), BnbColors.Olive.copy(alpha = 0.12f))
                            )
                        )
                        .border(1.dp, BnbColors.Olive.copy(alpha = 0.3f), CircleShape)
                )

                Row(Modifier.fillMaxSize()) {
                    tabs.forEach { tab ->
                        TabItem(
                            tab = tab,
                            isSelected = tab == selected,
                            badge = if (tab == AppTab.CART) cartCount else 0,
                            reduced = reduced,
                            onClick = { onSelect(tab) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabItem(
    tab: AppTab,
    isSelected: Boolean,
    badge: Int,
    reduced: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color by animateColorAsState(
        targetValue = if (isSelected) BnbColors.Olive else BnbColors.Brown,
        animationSpec = tween(if (reduced) 0 else 250),
        label = "tabColor",
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.18f else 1f,
        animationSpec = if (reduced) snap() else spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "tabScale",
    )
    val description = when {
        tab == AppTab.CART && badge > 0 -> "Keranjang, $badge item"
        else -> tab.label.lowercase().replaceFirstChar { it.uppercase() }
    }
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick)
            .semantics {
                this.selected = isSelected
                contentDescription = description
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Icon(
                imageVector = tab.icon(),
                contentDescription = null,
                tint = color,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationY = if (isSelected) -1.dp.toPx() else 0f
                    },
            )
            if (tab == AppTab.CART) {
                CountBadge(count = badge, modifier = Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-8).dp))
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = tab.label,
            color = color,
            fontSize = 10.5.sp,
            lineHeight = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.05.em,
            maxLines = 1,
        )
    }
}
