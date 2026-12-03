package com.bnbcemilan.app.ui.menu

import com.bnbcemilan.app.ui.components.pressScale
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.Placeholder
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.InlineTextContent
import com.bnbcemilan.app.core.Money
import com.bnbcemilan.app.domain.MenuRules
import com.bnbcemilan.app.domain.model.Product
import com.bnbcemilan.app.ui.icons.BnbIcons
import com.bnbcemilan.app.ui.theme.BnbColors

internal val CardShape = RoundedCornerShape(18.dp)

/**
 * Menandai satu produk yang baru berhasil dimasukkan ke keranjang: tombol + di kartunya berubah jadi ✓,
 * lalu kembali ke + sendiri. Disediakan lewat [LocalAddedFlash] oleh Beranda & Menu supaya tidak perlu
 * diteruskan lewat tiap lapis parameter.
 */
@Stable
class AddedFlash {
    var id by mutableStateOf<String?>(null)
        private set
    private var serial by mutableIntStateOf(0)

    suspend fun flash(productId: String, holdMs: Long = 1500L) {
        val mine = ++serial
        id = productId
        try {
            delay(holdMs)
        } finally {
            if (serial == mine) id = null
        }
    }
}

internal val LocalAddedFlash = staticCompositionLocalOf<AddedFlash?> { null }
private val SoldRed = Color(0xFFD61F26)

/** Kartu produk (port `cardHtml` + `metaHtml`). Ketuk kartu = detail & ulasan; tombol + = tambah. */
@Composable
fun ProductCard(
    product: Product,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    /** Versi ringkas untuk baris geser di Beranda (font, jarak, dan tombol + lebih kecil). */
    compact: Boolean = false,
) {
    val sold = product.isSold
    val dim = if (sold) 0.38f else 1f
    val flash = LocalAddedFlash.current
    val justAdded by remember(flash, product.id) { derivedStateOf { flash?.id == product.id } }
    Box(
        modifier
            .pressScale(0.97f)
            .then(if (compact) Modifier.bottomSoftShadow(CardShape) else Modifier.shadow(2.dp, CardShape, clip = false))
            .background(BnbColors.White, CardShape)
            .borderBehindContent(1.dp, BnbColors.Line.copy(alpha = 0.6f), 18.dp)
            .clickable(onClick = onOpen, role = Role.Button),
    ) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(if (sold) Color.White.copy(alpha = 0.55f) else Color.Transparent)
                    .padding(
                        start = if (compact) 10.dp else 12.dp,
                        end = if (compact) 10.dp else 12.dp,
                        top = if (compact) 10.dp else 14.dp,
                        bottom = if (compact) 8.dp else 12.dp,
                    ),
            ) {
                Text(
                    product.name,
                    fontSize = if (compact) 15.sp else 16.sp, lineHeight = if (compact) 20.sp else 21.sp,
                    fontWeight = FontWeight.SemiBold, color = BnbColors.Dark,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.alpha(dim),
                )
                if (product.desc.isNotEmpty()) {
                    Text(
                        product.desc,
                        fontSize = if (compact) 13.sp else 14.sp, lineHeight = if (compact) 18.sp else 19.sp, color = BnbColors.Muted,
                        maxLines = if (compact) 2 else 3, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 3.dp).alpha(dim),
                    )
                }
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(if (compact) 4.dp else 10.dp))
                Row(
                    Modifier.fillMaxWidth().height(if (compact) 46.dp else 52.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Harga mengecil sendiri bila tidak muat di samping tombol + (tidak lagi terpotong "Rp10.00").
                    com.bnbcemilan.app.ui.components.FitText(
                        Money.formatRp(product.price),
                        fontSize = if (compact) 16.sp else 17.sp, fontWeight = FontWeight.Bold, color = BnbColors.Olive,
                        textDecoration = if (sold) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f).alpha(dim),
                    )
                    if (!sold) AddButton(name = product.name, compact = compact, added = justAdded, onClick = onAdd)
                }
                MetaRow(product, onOpen, compact)
            }
        }
        // Badge Best Seller = overlay di tepi atas kartu (setengah menjorok keluar), jadi tidak menambah
        // tinggi kartu dan kartu di sebelahnya tidak ikut ditarik / berspasi kosong.
        if ((product.bestSeller ?: 0) > 0) {
            BestSellerBadge(
                Modifier
                    .align(Alignment.TopStart)
                    .offset(x = if (compact) 10.dp else 12.dp, y = (-11).dp),
            )
        }
        if (sold) SoldStamp(Modifier.matchParentSize())
    }
}

@Composable
private fun AddButton(name: String, compact: Boolean, added: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Berhasil: lingkaran jadi hijau olive + ✓, lalu kembali oranye + (warna dianimasikan halus).
    val fill by animateColorAsState(
        when {
            added -> BnbColors.Olive
            pressed -> BnbColors.OrangeDeep
            else -> BnbColors.Orange
        },
        animationSpec = tween(220), label = "addFill",
    )
    val scale by androidx.compose.animation.core.animateFloatAsState(
        when {
            pressed -> 0.88f
            added -> 1.08f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "addScale",
    )
    Box(
        Modifier
            .size(if (compact) 46.dp else 52.dp)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = if (added) "$name masuk keranjang" else "Tambah $name" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .scale(scale)
                .size(if (compact) 40.dp else 46.dp)
                .shadow(4.dp, CircleShape, ambientColor = fill, spotColor = fill)
                .background(fill, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            // Ikon simetris (bukan huruf "+") supaya tepat di tengah lingkaran.
            AnimatedContent(
                targetState = added,
                transitionSpec = {
                    (scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), initialScale = 0.3f) + fadeIn(tween(140))) togetherWith
                        (scaleOut(tween(120), targetScale = 0.3f) + fadeOut(tween(100)))
                },
                label = "addIcon",
            ) { isAdded ->
                Icon(
                    if (isAdded) BnbIcons.Check else BnbIcons.Plus,
                    contentDescription = null, tint = BnbColors.White,
                    modifier = Modifier.size(if (compact) 22.dp else 26.dp),
                )
            }
        }
    }
}

private const val STAR_ID = "star"

/** "(bintang) 4.9 | 125 terjual" atau "No Rating | 125 terjual". Terjual hanya bila datanya ada. */
@Composable
private fun MetaRow(p: Product, onOpen: () -> Unit, compact: Boolean) {
    val has = MenuRules.hasRating(p)
    val rating = if (has) MenuRules.ratingText(p.ratingAvg ?: 0.0) else null
    val label = "Lihat ulasan ${p.name}" + (if (has) ": rating $rating dari ${p.ratingCount} ulasan" else "")
    val text = buildAnnotatedString {
        if (has) {
            appendInlineContent(STAR_ID, "bintang")
            append(" ")
            withStyle(SpanStyle(color = BnbColors.Dark, fontWeight = FontWeight.SemiBold)) { append(rating) }
        } else {
            append("No Rating")
        }
        p.sold?.let {
            withStyle(SpanStyle(color = BnbColors.Line)) { append(" | ") }
            append(Money.soldText(it))
        }
    }
    val baseSize = if (compact) 13.sp else 13.5.sp
    var fontSize by remember(text, baseSize) { mutableStateOf(baseSize) }
    var metaReady by remember(text, baseSize) { mutableStateOf(false) }
    Text(
        text,
        inlineContent = mapOf(
            STAR_ID to InlineTextContent(Placeholder(14.sp, 14.sp, PlaceholderVerticalAlign.TextCenter)) {
                Icon(BnbIcons.StarFilled, contentDescription = null, tint = BnbColors.Orange, modifier = Modifier.fillMaxSize())
            },
        ),
        fontSize = fontSize, lineHeight = 18.sp, color = BnbColors.Muted,
        // Selalu satu baris: bila tak muat (kartu sempit / font HP besar), huruf dikecilkan bertahap
        // sampai muat; batas bawah 9 sp, lewat dari itu dipotong dengan "...". Hanya lebar yang dihitung:
        // kalau tinggi kartu pas-pasan, overflow vertikal tidak boleh ikut mengecilkan huruf.
        maxLines = 1,
        softWrap = false,
        // Clip selama mengecil (dengan Ellipsis, didOverflowWidth tidak terdeteksi sehingga huruf tak pernah mengecil);
        // baru Ellipsis di ukuran terkecil. Teks digambar setelah ukurannya pas supaya tidak berkedip.
        overflow = if (fontSize.value <= 9f) TextOverflow.Ellipsis else TextOverflow.Clip,
        onTextLayout = { layout ->
            if (layout.didOverflowWidth && fontSize.value > 9f) fontSize = (fontSize.value * 0.92f).coerceAtLeast(9f).sp
            else metaReady = true
        },
        modifier = Modifier
            .drawWithContent { if (metaReady) drawContent() }
            .padding(top = if (compact) 2.dp else 6.dp)
            .clickable(onClick = onOpen)
            .semantics { contentDescription = label },
    )
}

@Composable
fun BestSellerBadge(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier
            .shadow(3.dp, shape, ambientColor = BnbColors.Orange, spotColor = BnbColors.Orange)
            .background(BnbColors.Orange, shape)
            .padding(start = 7.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(BnbIcons.Flame, contentDescription = null, tint = BnbColors.White, modifier = Modifier.size(11.dp))
        Text(
            "BEST SELLER",
            fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp, color = BnbColors.White, maxLines = 1,
        )
    }
}

/** Cap merah miring "SOLD OUT" dengan dua cincin tipis (port .sold-stamp). Cincin digambar, bukan diukur, supaya tinggi kartu tidak berubah. */
@Composable
private fun SoldStamp(modifier: Modifier = Modifier) {
    Box(
        modifier
            .semantics { contentDescription = "Sold out, belum tersedia" }
            .drawBehind {
                val outer = minOf(size.height * 0.84f, size.width * 0.96f) / 2f
                val inner = minOf(size.height * 0.70f, size.width * 0.82f) / 2f
                drawCircle(SoldRed.copy(alpha = 0.55f), radius = outer - 1.5.dp.toPx(), style = Stroke(width = 3.dp.toPx()))
                drawCircle(SoldRed.copy(alpha = 0.4f), radius = inner - 0.75.dp.toPx(), style = Stroke(width = 1.5.dp.toPx()))
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "SOLD OUT",
            color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, letterSpacing = 0.7.sp,
            maxLines = 1,
            modifier = Modifier
                .rotate(-14f)
                .shadow(4.dp, RoundedCornerShape(8.dp), ambientColor = SoldRed, spotColor = SoldRed)
                .background(SoldRed, RoundedCornerShape(8.dp))
                .border(2.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

/** Bayangan tipis hanya di sisi bawah kotak: beberapa lapis transparan yang bergeser ke bawah (jalan di semua versi Android). */
internal fun Modifier.bottomSoftShadow(shape: RoundedCornerShape, color: Color = Color(0xFF2D2D2D)): Modifier =
    drawBehind {
        val corner = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx())
        for (i in 1..5) {
            val dy = i * 0.9.dp.toPx()
            val inset = (i * 0.4f).dp.toPx()
            drawRoundRect(
                color = color.copy(alpha = 0.05f),
                topLeft = androidx.compose.ui.geometry.Offset(inset, dy),
                size = androidx.compose.ui.geometry.Size(size.width - 2 * inset, size.height),
                cornerRadius = corner,
            )
        }
    }

/**
 * Garis tepi yang digambar DI BELAKANG isi. `Modifier.border` menggambar setelah anak-anaknya, sehingga
 * badge Best Seller yang menjorok ke tepi atas kartu tertimpa garisnya (tampak seperti dicoret).
 */
internal fun Modifier.borderBehindContent(width: androidx.compose.ui.unit.Dp, color: Color, corner: androidx.compose.ui.unit.Dp): Modifier =
    drawBehind {
        val w = width.toPx()
        val r = corner.toPx() - w / 2f
        drawRoundRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(w / 2f, w / 2f),
            size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r),
            style = Stroke(width = w),
        )
    }
