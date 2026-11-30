package com.bnbcemilan.app.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.core.Money
import com.bnbcemilan.app.domain.MenuRules
import com.bnbcemilan.app.domain.model.Product
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors

private val RowShape = RoundedCornerShape(22.dp)

/**
 * Kartu menu satu baris: gambar di kiri (pil rating oranye), nama + deskripsi + harga di tengah,
 * tombol + bulat hijau di kanan. Belum ada foto produk, jadi gambar memakai latar hangat + ikon garis.
 */
@Composable
internal fun MenuRowCard(
    product: Product,
    placeholderIcon: ImageVector,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sold = product.isSold
    val dim = if (sold) 0.4f else 1f
    Row(
        modifier
            .shadow(2.dp, RowShape, clip = false, ambientColor = Color(0x1A2D2D2D), spotColor = Color(0x1A2D2D2D))
            .background(BnbColors.White.copy(alpha = 0.95f), RowShape)
            .border(1.dp, BnbColors.Line.copy(alpha = 0.7f), RowShape)
            .clip(RowShape)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(100.dp)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFF6EAD2), Color(0xFFE7D3AE)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(placeholderIcon, contentDescription = null, tint = BnbColors.Brown.copy(alpha = 0.5f), modifier = Modifier.size(40.dp).alpha(dim))
            }
            if (sold) {
                Text(
                    "Habis",
                    color = BnbColors.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .background(Color(0xFFD61F26), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            } else if (MenuRules.hasRating(product)) {
                Row(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .background(BnbColors.Orange, RoundedCornerShape(999.dp))
                        .padding(start = 6.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(BnbIcons.Star, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(11.dp))
                    Text(
                        MenuRules.ratingText(product.ratingAvg ?: 0.0),
                        color = BnbColors.White, fontSize = 11.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { contentDescription = "Rating ${MenuRules.ratingText(product.ratingAvg ?: 0.0)}" },
                    )
                }
            }
        }
        Column(Modifier.weight(1f).heightIn(min = 100.dp)) {
            if ((product.bestSeller ?: 0) > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(BnbIcons.Flame, contentDescription = null, tint = BnbColors.Orange, modifier = Modifier.size(12.dp))
                    Text("Best Seller", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BnbColors.Orange)
                }
            }
            Text(
                product.name,
                fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.alpha(dim),
            )
            if (product.desc.isNotEmpty()) {
                Text(
                    product.desc,
                    fontSize = 12.sp, lineHeight = 16.sp, color = BnbColors.Muted,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp).alpha(dim),
                )
            }
            Box(Modifier.weight(1f))
            Text(
                Money.formatRp(product.price),
                fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.OliveDeep,
                textDecoration = if (sold) TextDecoration.LineThrough else null,
                maxLines = 1,
                modifier = Modifier.padding(top = 4.dp).alpha(dim),
            )
        }
        if (!sold) {
            Box(Modifier.heightIn(min = 100.dp), contentAlignment = Alignment.BottomEnd) {
                RowAddButton(product.name, onAdd)
            }
        }
    }
}

@Composable
private fun RowAddButton(name: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        Modifier
            .size(46.dp)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Tambah $name" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .scale(if (pressed) 0.88f else 1f)
                .size(36.dp)
                .background(if (pressed) BnbColors.Olive else BnbColors.OliveDeep, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(BnbIcons.Plus, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(20.dp))
        }
    }
}
