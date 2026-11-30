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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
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
import com.bnbcemilan.app.ui.components.CountBadge
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors

/**
 * Header: di Beranda hanya sapaan + lonceng; di tab lain ditambah logo dan sub-sapaan
 * (sama dengan aturan `body.view-home` di home.css).
 */
@Composable
fun AppHeader(
    isHome: Boolean,
    greeting: String,
    unreadCount: Int,
    onBellClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .statusBarsPadding()
            .wrapWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isHome) {
            val logoShape = CircleShape
            Box(
                Modifier
                    .size(60.dp)
                    .shadow(4.dp, logoShape, clip = false, ambientColor = Color(0x302D2D2D), spotColor = Color(0x302D2D2D))
                    .background(BnbColors.Cream, logoShape)
                    .border(1.dp, BnbColors.Line, logoShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = "BnB Cemilan",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(46.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                // Sapaan tanpa emoji: "Selamat pagi, Sobat Cemilan! 👋" -> "Selamat pagi,"
                Text(
                    text = greeting.substringBefore(',').trim() + ",",
                    fontSize = 13.sp,
                    color = BnbColors.Muted,
                    maxLines = 1,
                )
                Text(
                    text = "Sobat Cemilan!",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    color = BnbColors.OliveDeep,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Mau jajan apa hari ini?",
                    fontSize = 12.sp,
                    color = BnbColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = "BnB Cemilan",
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(48.dp).aspectRatio(492f / 512f),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = greeting,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = BnbColors.Dark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Mau jajan apa hari ini?",
                    fontSize = 12.sp,
                    color = BnbColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        BellButton(unreadCount, onBellClick)
    }
}

@Composable
private fun BellButton(unread: Int, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val description = if (unread > 0) "Notifikasi, $unread belum dibaca" else "Notifikasi"
    Box(
        modifier = Modifier
            .size(46.dp)
            .shadow(3.dp, CircleShape, clip = false, ambientColor = Color(0x1A2D2D2D), spotColor = Color(0x1A2D2D2D))
            .background(Color.White.copy(alpha = 0.8f), CircleShape)
            .border(1.dp, BnbColors.Line, CircleShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = BnbIcons.Bell,
            contentDescription = description,
            tint = BnbColors.Brown,
            modifier = Modifier.size(22.dp),
        )
        CountBadge(count = unread, modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp))
    }
}
