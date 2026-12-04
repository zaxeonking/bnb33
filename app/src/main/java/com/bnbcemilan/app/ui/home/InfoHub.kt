package com.bnbcemilan.app.ui.home

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.zIndex
import com.bnbcemilan.app.ui.components.HeaderBridge
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.bnbcemilan.app.R
import com.bnbcemilan.app.core.StoreConfig
import com.bnbcemilan.app.ui.components.Links
import com.bnbcemilan.app.ui.components.pressScale
import com.bnbcemilan.app.ui.components.staggerIn
import com.bnbcemilan.app.ui.components.rememberReducedMotion
import com.bnbcemilan.app.ui.components.wrapWidth
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors
import java.time.LocalDate
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import com.bnbcemilan.app.data.api.ProductReview
import com.bnbcemilan.app.data.repo.CatalogState
import com.bnbcemilan.app.data.repo.CatalogStatus
import com.bnbcemilan.app.domain.MenuRules
import com.bnbcemilan.app.domain.MenuSection
import com.bnbcemilan.app.domain.MenuView
import com.bnbcemilan.app.domain.model.Category
import com.bnbcemilan.app.ui.components.ErrorState
import com.bnbcemilan.app.ui.components.HomeSectionsSkeleton
import com.bnbcemilan.app.ui.menu.ProductCard
import com.bnbcemilan.app.ui.menu.ProductSheet
import com.bnbcemilan.app.ui.menu.addMany
import com.bnbcemilan.app.ui.menu.addedToast
import kotlinx.coroutines.launch

/** Empat panel info (satu tampil sekali waktu). Nama dipakai untuk menyimpan state. */
enum class HomePanel { KONTAK, CARA, SOSIAL, TIM, NOTIF, KEBIJAKAN }

private const val ADMIN_EMAIL = "anrasyauqiybahij@gmail.com"
private const val ADMIN_NAME = "Anra Syauqiy Bahij"
private const val IG_URL = "https://www.instagram.com/anra_bahij?jplx=aXIzdW13NW14dnli"
private const val TIKTOK_URL = "https://www.tiktok.com/@anrabahij"

// ------------------------------------------------------------------ Tombol & panel info (dipindah dari Beranda ke Profil)

private data class HubItem(
    val panel: HomePanel,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
)

private val HubItems = listOf(
    HubItem(HomePanel.KONTAK, "Kontak Admin", "WhatsApp & Email", BnbIcons.ChatContact, BnbColors.Olive),
    HubItem(HomePanel.CARA, "Cara Pesan", "4 langkah mudah", BnbIcons.Phone, BnbColors.Orange),
    HubItem(HomePanel.SOSIAL, "Sosial Media", "Instagram & TikTok", BnbIcons.Globe, BnbColors.Brown),
    HubItem(HomePanel.TIM, "Tim Pengembang", "Anra & Aziz", BnbIcons.Code, BnbColors.Dark),
    HubItem(HomePanel.KEBIJAKAN, "Kebijakan & Privasi", "Data yang kami pakai", BnbIcons.Lock, BnbColors.OliveDeep),
)

/** Empat tombol info (Kontak Admin, Cara Pesan, Sosial Media, Tim Pengembang), ditumpuk penuh lebar. Dipakai di tab Profil. */
@Composable
fun InfoHubButtons(onOpen: (HomePanel) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HubItems.forEachIndexed { i, item ->
            HubButton(item, { onOpen(item.panel) }, Modifier.fillMaxWidth().staggerIn(i + 3))
        }
    }
}

@Composable
private fun HubButton(item: HubItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .pressScale(0.97f)
            .shadow(3.dp, shape, ambientColor = Color(0x1A2D2D2D), spotColor = Color(0x1A2D2D2D))
            .clip(shape)
            .background(BnbColors.White)
            .border(1.5.dp, BnbColors.Line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 76.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(52.dp).background(item.color, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(item.icon, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(28.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BnbColors.Dark)
            Text(item.subtitle, fontSize = 13.sp, color = BnbColors.Muted)
        }
        Text("›", fontSize = 28.sp, color = BnbColors.Orange, modifier = Modifier.padding(bottom = 3.dp))
    }
}

// ------------------------------------------------------------------ Panel

@Composable
fun PanelBackButton(onClick: () -> Unit) {
    Box(Modifier.wrapWidth().padding(top = 14.dp)) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .background(BnbColors.White)
                .border(1.5.dp, BnbColors.Line, RoundedCornerShape(50))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(start = 10.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(BnbIcons.Back, contentDescription = null, tint = BnbColors.OliveDeep, modifier = Modifier.size(18.dp))
            Text("Kembali", color = BnbColors.OliveDeep, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String? = null) {
    Text(
        title,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        color = BnbColors.OliveDeep,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().semantics { heading() },
    )
    if (subtitle != null) {
        Text(subtitle, fontSize = 14.sp, color = BnbColors.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun HowPanel() {
    Column(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "Pesan lewat aplikasi dalam 4 langkah mudah.",
            fontSize = 14.sp, color = BnbColors.Muted, textAlign = TextAlign.Center,
            modifier = Modifier.wrapWidth().fillMaxWidth(),
        )
        Spacer(Modifier.height(18.dp))
        HowToCarousel()
    }
}

@Composable
internal fun CardColumn(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(3.dp, shape, ambientColor = Color(0x1A2D2D2D), spotColor = Color(0x1A2D2D2D))
            .clip(shape)
            .background(BnbColors.White)
            .border(1.5.dp, BnbColors.Line, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

@Composable
internal fun ContactLink(
    title: String,
    subtitle: String,
    icon: ImageVector,
    background: Brush,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 60.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(42.dp).background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(subtitle, color = Color.White.copy(alpha = 0.92f), fontSize = 12.sp, lineHeight = 15.sp)
        }
    }
}

internal fun solid(c: Color) = Brush.linearGradient(listOf(c, c))

@Composable
fun ContactPanel() {
    val context = LocalContext.current
    fun failed() = Toast.makeText(context, "Tidak ada aplikasi yang bisa membuka tautan ini.", Toast.LENGTH_SHORT).show()
    Column(Modifier.wrapWidth(520.dp).padding(top = 14.dp)) {
        CardColumn {
            ContactLink(
                title = "WhatsApp Admin",
                subtitle = "Chat langsung untuk bertanya atau memesan",
                icon = BnbIcons.WhatsApp,
                background = solid(Color(0xFF1FA855)),
            ) {
                val text = android.net.Uri.encode("Halo Admin BnB Cemilan, saya ingin bertanya.")
                if (!Links.open(context, "https://wa.me/${StoreConfig.WHATSAPP_NUMBER}?text=$text")) failed()
            }
            Text(
                "Nama: $ADMIN_NAME",
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = BnbColors.Dark,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
            )
            ContactLink(
                title = "Kirim Email",
                subtitle = ADMIN_EMAIL,
                icon = BnbIcons.Mail,
                background = solid(BnbColors.Brown),
            ) {
                if (!Links.email(context, ADMIN_EMAIL, "Pertanyaan BnB Cemilan")) failed()
            }
        }
    }
}

@Composable
fun SocialPanel() {
    val context = LocalContext.current
    fun failed() = Toast.makeText(context, "Tidak ada aplikasi yang bisa membuka tautan ini.", Toast.LENGTH_SHORT).show()
    Column(Modifier.wrapWidth(520.dp).padding(top = 14.dp)) {
        CardColumn {
            ContactLink(
                title = "Instagram",
                subtitle = "@anra_bahij",
                icon = BnbIcons.Instagram,
                background = Brush.linearGradient(listOf(Color(0xFFF9A03F), Color(0xFFE1306C), Color(0xFF7B3FE4))),
            ) { if (!Links.open(context, IG_URL)) failed() }
            ContactLink(
                title = "TikTok",
                subtitle = "@anrabahij",
                icon = BnbIcons.TikTok,
                background = solid(Color(0xFF111111)),
            ) { if (!Links.open(context, TIKTOK_URL)) failed() }
        }
    }
}



@Composable
fun PrivacyPanel() {
    val context = LocalContext.current
    fun failed() = Toast.makeText(context, "Tidak ada aplikasi yang bisa membuka tautan ini.", Toast.LENGTH_SHORT).show()
    Column(Modifier.wrapWidth(520.dp).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Terakhir diperbarui: $POLICY_UPDATED",
            fontSize = 12.sp, lineHeight = 16.sp, color = BnbColors.Muted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Text(
            POLICY_INTRO,
            fontSize = 14.sp, lineHeight = 21.sp, color = BnbColors.Dark,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        PolicySections.forEachIndexed { i, section ->
            CardColumn {
                Text(
                    "${i + 1}. ${section.title}",
                    fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, color = BnbColors.OliveDeep,
                    modifier = Modifier.semantics { heading() },
                )
                section.paragraphs.forEach {
                    Text(it, fontSize = 13.5.sp, lineHeight = 20.sp, color = BnbColors.Dark)
                }
                section.bullets.forEach {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("\u2022", fontSize = 13.5.sp, lineHeight = 20.sp, color = BnbColors.Orange, fontWeight = FontWeight.Bold)
                        Text(it, fontSize = 13.5.sp, lineHeight = 20.sp, color = BnbColors.Dark, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        CardColumn {
            Text(
                "${PolicySections.size + 1}. Kontak",
                fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, color = BnbColors.OliveDeep,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "Pertanyaan atau permintaan penghapusan data? Hubungi admin: $ADMIN_NAME.",
                fontSize = 13.5.sp, lineHeight = 20.sp, color = BnbColors.Dark,
            )
            ContactLink(
                title = "WhatsApp Admin",
                subtitle = "Tanya atau minta penghapusan data",
                icon = BnbIcons.WhatsApp,
                background = solid(Color(0xFF1FA855)),
            ) {
                val text = android.net.Uri.encode("Halo Admin BnB Cemilan, saya ingin bertanya tentang kebijakan privasi.")
                if (!Links.open(context, "https://wa.me/${StoreConfig.WHATSAPP_NUMBER}?text=$text")) failed()
            }
            ContactLink(
                title = "Kirim Email",
                subtitle = ADMIN_EMAIL,
                icon = BnbIcons.Mail,
                background = solid(BnbColors.Brown),
            ) {
                if (!Links.email(context, ADMIN_EMAIL, "Kebijakan Privasi BnB Cemilan")) failed()
            }
        }
    }
}

/** Judul halaman penuh untuk tiap panel info. */
fun HomePanel.pageTitle(): String = when (this) {
    HomePanel.KONTAK -> "Kontak Admin"
    HomePanel.CARA -> "Cara Pesan"
    HomePanel.SOSIAL -> "Sosial Media"
    HomePanel.TIM -> "Tim Pengembang"
    HomePanel.NOTIF -> "Cek Notifikasi"
    HomePanel.KEBIJAKAN -> "Kebijakan & Privasi"
}

/**
 * Halaman penuh untuk panel info (seperti Checkout): tanpa header sapaan & tab bar,
 * judul di tengah, tombol kembali di kiri. Dipanggil dari AppRoot.
 */
@Composable
fun InfoPageScreen(
    panel: HomePanel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onResyncPush: (suspend () -> Unit)? = null,
) {
    // Tim Pengembang punya halaman sendiri (header ilustrasi menggantikan judul & tombol kembali bawaan).
    if (panel == HomePanel.TIM) {
        com.bnbcemilan.app.ui.tabs.DeveloperPage(onBack = onBack, modifier = modifier.fillMaxSize())
        return
    }
    Column(modifier.fillMaxSize().background(BnbColors.Cream), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.wrapWidth(520.dp).height(56.dp)) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .size(44.dp)
                        .clickable(role = Role.Button, onClick = onBack)
                        .semantics { contentDescription = "Kembali" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(BnbIcons.Back, contentDescription = null, tint = BnbColors.OliveDeep, modifier = Modifier.size(24.dp))
                }
                Text(
                    panel.pageTitle(),
                    fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = BnbColors.OliveDeep,
                    modifier = Modifier.align(Alignment.Center).semantics { heading() },
                )
            }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState(), flingBehavior = com.bnbcemilan.app.ui.components.rememberLenisFling())
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (panel) {
                HomePanel.KONTAK -> ContactPanel()
                HomePanel.CARA -> HowPanel()
                HomePanel.SOSIAL -> SocialPanel()
                HomePanel.TIM -> Unit // ditangani DeveloperPage di atas
                HomePanel.NOTIF -> NotifCheckPanel(onResyncPush)
                HomePanel.KEBIJAKAN -> PrivacyPanel()
            }
        }
    }
}
