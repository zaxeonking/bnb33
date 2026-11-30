package com.bnbcemilan.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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

private val CardShape = RoundedCornerShape(22.dp)
private val HeartOn = Color(0xFFD61F26)

/**
 * Kartu produk gaya Beranda: area gambar di atas (pil rating kiri, hati kanan), lalu nama,
 * harga, dan tombol + bulat. Belum ada foto produk di data, jadi area gambar memakai
 * latar hangat dengan ikon garis kategori.
 */
@Composable
internal fun HomeProductCard(
    product: Product,
    placeholderIcon: ImageVector,
    favorite: Boolean,
    onToggleFav: () -> Unit,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sold = product.isSold
    val dim = if (sold) 0.4f else 1f
    Column(
        modifier
            .shadow(3.dp, CardShape, clip = false, ambientColor = Color(0x1A2D2D2D), spotColor = Color(0x1A2D2D2D))
            .background(BnbColors.White, CardShape)
            .border(1.dp, BnbColors.Line.copy(alpha = 0.7f), CardShape)
            .clip(CardShape)
            .clickable(role = Role.Button, onClick = onOpen),
    ) {
        Box(Modifier.fillMaxWidth().padding(8.dp).height(104.dp)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFF6EAD2), Color(0xFFE7D3AE)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(placeholderIcon, contentDescription = null, tint = BnbColors.Brown.copy(alpha = 0.5f), modifier = Modifier.size(46.dp).alpha(dim))
            }
            if (MenuRules.hasRating(product)) {
                Row(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(BnbColors.OliveDeep, RoundedCornerShape(999.dp))
                        .padding(start = 7.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(BnbIcons.Star, contentDescription = null, tint = Color(0xFFFFB84D), modifier = Modifier.size(11.dp))
                    Text(
                        MenuRules.ratingText(product.ratingAvg ?: 0.0),
                        color = BnbColors.White, fontSize = 11.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { contentDescription = "Rating ${MenuRules.ratingText(product.ratingAvg ?: 0.0)}" },
                    )
                }
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onToggleFav)
                    .semantics { contentDescription = if (favorite) "Hapus ${product.name} dari favorit" else "Favoritkan ${product.name}" },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(30.dp).background(BnbColors.White.copy(alpha = 0.92f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(
                        BnbIcons.Heart,
                        contentDescription = null,
                        tint = if (favorite) HeartOn else BnbColors.Dark,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            if (sold) {
                Text(
                    "Habis",
                    color = BnbColors.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .background(Color(0xFFD61F26), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp, bottom = 8.dp)) {
            Text(
                product.name,
                fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = BnbColors.Dark,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(min = 36.dp).alpha(dim),
            )
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Money.formatRp(product.price),
                    fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = BnbColors.OliveDeep,
                    textDecoration = if (sold) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).alpha(dim),
                )
                if (!sold) AddCircle(product.name, onAdd)
            }
        }
    }
}

@Composable
private fun AddCircle(name: String, onClick: () -> Unit) {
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
                .background(if (pressed) BnbColors.OrangeDeep else BnbColors.Orange, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(BnbIcons.Plus, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(20.dp))
        }
    }
}
