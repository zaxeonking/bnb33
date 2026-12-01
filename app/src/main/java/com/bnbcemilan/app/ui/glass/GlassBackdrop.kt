package com.bnbcemilan.app.ui.glass

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import com.bnbcemilan.app.ui.theme.BnbColors
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Sumber latar untuk panel kaca. Isi layar yang berada di belakang panel direkam ke satu
 * [GraphicsLayer] ([glassSource]); panel ([glassPanel]) menggambar salinan terburamkan dari bagian
 * yang tepat berada di belakangnya. Di Android 11 ke bawah tak ada blur lapisan (RenderEffect baru
 * API 31), jadi [layer] kosong dan panel memakai cadangan: latar translusen + garis tepi.
 */
@Stable
class GlassBackdrop internal constructor(internal val layer: GraphicsLayer?) {
    /** true bila blur sungguhan dipakai (Android 12+). */
    val blurSupported: Boolean get() = layer != null

    /** Pojok kiri-atas sumber dalam koordinat akar; belum diketahui sebelum tata letak pertama. */
    internal var origin by mutableStateOf(Offset.Unspecified)
}

@Composable
fun rememberGlassBackdrop(): GlassBackdrop {
    val supported = GlassRules.supportsBlur(Build.VERSION.SDK_INT)
    val layer = if (supported) rememberGraphicsLayer() else null
    return remember(layer) { GlassBackdrop(layer) }
}

/**
 * Tandai area yang menjadi "latar" panel kaca. Pasang di wadah isi halaman (di bawah header, di
 * belakang tab bar) dan beri latar solid SESUDAH modifier ini supaya ikut terekam:
 * `.glassSource(b).background(Cream)`. Tanpa blur (Android 11-) modifier ini tidak melakukan apa-apa.
 */
fun Modifier.glassSource(backdrop: GlassBackdrop): Modifier {
    val layer = backdrop.layer ?: return this
    return this
        .onGloballyPositioned { backdrop.origin = it.positionInRoot() }
        .drawWithContent {
            layer.record(
                density = this,
                layoutDirection = layoutDirection,
                size = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            ) {
                this@drawWithContent.drawContent()
            }
            drawLayer(layer)
        }
}

private val SheenWhite = Color.White
private val RimBrown = BnbColors.Brown
private val TintTop = Color(0xFFFFFDF8)
private val TintBottom = Color(0xFFF8F5F0)

/**
 * Latar kaca: salinan latar yang diburamkan + disaturasi (bila didukung), lapisan warna gradasi,
 * pantulan cahaya, dan garis tepi dalam. Gambar semuanya di BELAKANG isi panel. Bayangan dan garis
 * tepi luar tetap dipasang pemanggil (`shadow`, `border`).
 */
@Composable
fun Modifier.glassPanel(backdrop: GlassBackdrop, shape: Shape): Modifier {
    val layer = backdrop.layer
    val blurLayer = if (layer != null) rememberGraphicsLayer() else null
    val blur = blurLayer != null
    var panelOrigin by remember { mutableStateOf(Offset.Unspecified) }

    val densityValue = LocalDensity.current.density
    val radiusPx = GlassRules.BLUR_RADIUS_DP * densityValue
    val blurEffect = remember(radiusPx) { BlurEffect(radiusPx, radiusPx, TileMode.Clamp) }
    val saturation = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(GlassRules.SATURATION) })
    }
    val tint = remember(blur) { GlassRules.tint(blur) }
    // Butiran kasar halus (noise) yang diulang sebagai ubin; dibuat sekali.
    val grain = remember {
        val n = GlassRules.GRAIN_TILE_PX
        val rnd = java.util.Random(33)
        val px = IntArray(n * n) {
            val a = (rnd.nextFloat() * GlassRules.GRAIN_ALPHA * 255f).toInt()
            val v = if (rnd.nextBoolean()) 0xFFFFFF else 0x5A4630
            (a shl 24) or v
        }
        val bmp = android.graphics.Bitmap.createBitmap(px, n, n, android.graphics.Bitmap.Config.ARGB_8888)
        ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }

    return this
        .then(if (blur) Modifier.onGloballyPositioned { panelOrigin = it.positionInRoot() } else Modifier)
        .drawBehind {
            val outline = shape.createOutline(size, layoutDirection, this)
            val clip = outlinePath(outline)
            val source = backdrop.origin

            if (layer != null && blurLayer != null && source.isSpecified && panelOrigin.isSpecified) {
                // Area blur dibuat lebih besar dari panel agar tepinya punya tetangga sungguhan.
                val pad = GlassRules.edgePadPx(radiusPx).toFloat()
                val layerSize = IntSize(
                    ceil(size.width + 2f * pad).toInt(),
                    ceil(size.height + 2f * pad).toInt(),
                )
                blurLayer.renderEffect = blurEffect
                blurLayer.colorFilter = saturation
                val dx = source.x - panelOrigin.x
                val dy = source.y - panelOrigin.y
                blurLayer.record(
                    density = this,
                    layoutDirection = layoutDirection,
                    size = layerSize,
                ) {
                    translate(left = pad + dx, top = pad + dy) { drawLayer(layer) }
                }
                clipPath(clip) {
                    translate(left = -pad, top = -pad) { drawLayer(blurLayer) }
                }
            }

            // Lapisan warna: bening di atas blur, hampir pekat sebagai cadangan.
            val top = if (blur) TintTop else BnbColors.Cream
            val bottom = if (blur) TintBottom else BnbColors.Cream
            drawOutlinePath(
                outline,
                Brush.verticalGradient(
                    listOf(top.copy(alpha = tint.top), bottom.copy(alpha = tint.bottom)),
                ),
            )

            // Tekstur kasar halus di atas lapisan warna.
            clipPath(clip) { drawRect(grain) }

            // Pantulan cahaya lembut dari kiri-atas.
            val line = GlassRules.sheenLine(size.width, size.height)
            clipPath(clip) {
                drawRect(
                    Brush.linearGradient(
                        0f to SheenWhite.copy(alpha = GlassRules.SHEEN_ALPHA),
                        GlassRules.SHEEN_END to SheenWhite.copy(alpha = 0f),
                        start = Offset(line.x0, line.y0),
                        end = Offset(line.x1, line.y1),
                    ),
                )
            }

            // Garis tepi dalam: sorot putih di atas, bayangan cokelat tipis di bawah.
            val rim = 1f * densityValue
            inset(rim) {
                val inner = shape.createOutline(size, layoutDirection, this)
                drawOutlinePath(
                    inner,
                    Brush.verticalGradient(
                        0f to SheenWhite.copy(alpha = GlassRules.RIM_TOP_ALPHA),
                        0.45f to SheenWhite.copy(alpha = 0f),
                        0.7f to RimBrown.copy(alpha = 0f),
                        1f to RimBrown.copy(alpha = GlassRules.RIM_BOTTOM_ALPHA),
                    ),
                    style = Stroke(width = GlassRules.RIM_WIDTH_DP * densityValue),
                )
            }
        }
}

/** `drawOutline` bawaan Compose tidak bisa dipakai dari luar pustaka, jadi digambar lewat Path. */
private fun DrawScope.drawOutlinePath(outline: Outline, brush: Brush, style: DrawStyle = Fill) {
    drawPath(outlinePath(outline), brush, style = style)
}

private fun outlinePath(outline: Outline): Path = when (outline) {
    is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
    is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
    is Outline.Generic -> outline.path
}

/**
 * Gelembung kaca kecil di belakang ikon yang terangkat saat jari menggeser tab bar (`.tab__ico::before`
 * di web). [amount] 0..1 = seberapa terangkat ikon; 0 tidak menggambar apa pun. Digambar di tengah area
 * ikon dan ikut transformasi pemanggil.
 */
internal fun DrawScope.drawGlassBubble(amount: Float) {
    val a = amount.coerceIn(0f, 1f)
    if (a <= 0.01f) return
    val d = density
    val r = GlassRules.BUBBLE_DP / 2f * d * GlassRules.bubbleScale(a)
    val c = center
    // Bayangan hijau lembut di bawah gelembung.
    drawCircle(BnbColors.Olive.copy(alpha = 0.10f * a), radius = r + 3f * d, center = Offset(c.x, c.y + 5f * d))
    // Sorot dari kiri-atas, memudar ke tepi (radial-gradient 32% 26% pada CSS).
    val focus = Offset(c.x - 9f * d, c.y - 12f * d)
    drawCircle(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = a),
            0.14f to Color.White.copy(alpha = a),
            0.42f to Color.White.copy(alpha = 0.45f * a),
            0.74f to Color.White.copy(alpha = 0.12f * a),
            center = focus,
            radius = 50f * d * GlassRules.bubbleScale(a),
        ),
        radius = r,
        center = c,
    )
    drawCircle(Color.White.copy(alpha = 0.85f * a), radius = r, center = c, style = Stroke(width = 1f * d))
}
