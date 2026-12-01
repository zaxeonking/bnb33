package com.bnbcemilan.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.R
import androidx.compose.ui.graphics.graphicsLayer
import com.bnbcemilan.app.ui.components.CountBadge
import com.bnbcemilan.app.ui.components.pressScale
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors

/** Header yang sama di semua tab (Beranda, Menu, Keranjang, Pesanan): logo bulat, sapaan, dan lonceng. */
@Composable
fun AppHeader(
    greeting: String,
    unreadCount: Int,
    onBellClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Tema sama dengan layar istirahat: gradasi olive + dua lingkaran putih transparan.
    // Bawah rata + warna akhir = Olive, supaya menyatu mulus dengan HeaderBridge di bawahnya.
    Box(
        modifier
            .fillMaxWidth()
            .clip(androidx.compose.ui.graphics.RectangleShape)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color(0xFF6B8A3A),
                        1f to BnbColors.Olive,
                    )
                )
                // Lingkaran kanan dibuat utuh (tidak terpotong tepi bawah/kanan header).
                val r = minOf(64.dp.toPx(), size.height / 2f - 6.dp.toPx())
                drawCircle(Color.White.copy(alpha = 0.09f), r, Offset(size.width - r - 14.dp.toPx(), size.height / 2f))
                drawCircle(Color.White.copy(alpha = 0.07f), 60.dp.toPx(), Offset(20.dp.toPx(), 0f))
            },
    ) {
    Row(
        modifier = Modifier
            .statusBarsPadding()
            .wrapWidth()
            .padding(top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val logoShape = RoundedCornerShape(18.dp)
        Box(
            Modifier
                .size(56.dp)
                .shadow(6.dp, logoShape, clip = false, ambientColor = Color(0x40000000), spotColor = Color(0x40000000))
                .background(BnbColors.Cream, logoShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = "BnB Cemilan",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(45.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            // Sapaan dipecah di koma: "Selamat pagi, Sobat Cemilan!" -> "Selamat pagi,"
            Text(
                text = greeting.substringBefore(',').trim() + ",",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
            )
            Text(
                text = "Sobat Cemilan!",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                lineHeight = 24.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Mau jajan apa hari ini?",
                fontSize = 12.sp,
                color = HeaderGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BellButton(unreadCount, onBellClick)
    }
    }
}

private val HeaderGold = Color(0xFFFFD08A)

@Composable
private fun BellButton(unread: Int, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val description = if (unread > 0) "Notifikasi, $unread belum dibaca" else "Notifikasi"
    // Lonceng bergoyang tiap beberapa detik selama ada notifikasi belum dibaca.
    val reduced = com.bnbcemilan.app.ui.components.rememberReducedMotion()
    val swing = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(unread, reduced) {
        if (unread > 0 && !reduced) {
            kotlinx.coroutines.delay(600)
            while (true) {
                for (a in listOf(16f, -14f, 10f, -6f, 0f)) swing.animateTo(a, androidx.compose.animation.core.tween(80))
                kotlinx.coroutines.delay(3800)
            }
        } else {
            swing.snapTo(0f)
        }
    }
    Box(
        modifier = Modifier
            .pressScale(0.9f)
            .size(46.dp)
            .background(Color.White.copy(alpha = 0.12f), CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = BnbIcons.Bell,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer { rotationZ = swing.value },
        )
        CountBadge(count = unread, modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp))
    }
}
