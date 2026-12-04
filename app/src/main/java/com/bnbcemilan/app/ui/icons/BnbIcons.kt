package com.bnbcemilan.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Ikon vektor sendiri (kanvas 24x24, gaya sama dengan SVG di web) supaya tidak perlu
 * pustaka material-icons-extended. Warna ditentukan oleh `Icon(tint = ...)`.
 * Path diambil dari SVG di index.html web v16.
 */
object BnbIcons {
    private fun stroke(name: String, width: Float, vararg paths: String): ImageVector {
        val b = ImageVector.Builder(
            name = name, defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 24f, viewportHeight = 24f,
        )
        for (d in paths) {
            b.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }

    private fun filled(name: String, d: String): ImageVector =
        ImageVector.Builder(
            name = name, defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 24f, viewportHeight = 24f,
        ).addPath(
            pathData = PathParser().parsePathString(d).toNodes(),
            fill = SolidColor(Color.Black),
        ).build()

    val Leaf: ImageVector by lazy {
        stroke("Leaf", 2.0f,
            "M11 20A7 7 0 0 1 9.8 6.1C15.5 5 17 4.48 19 2c1 2 2 4.18 2 8 0 5.5-4.78 10-10 10Z",
            "M2 21c0-3 1.85-5.36 5.08-6C9.5 14.52 12 13 13 12")
    }

    val Wheat: ImageVector by lazy {
        stroke("Wheat", 2.0f,
            "M2 22 16 8",
            "M3.47 12.53 5 11l1.53 1.53a3.5 3.5 0 0 1 0 4.94L5 19l-1.53-1.53a3.5 3.5 0 0 1 0-4.94Z",
            "M7.47 8.53 9 7l1.53 1.53a3.5 3.5 0 0 1 0 4.94L9 15l-1.53-1.53a3.5 3.5 0 0 1 0-4.94Z",
            "M11.47 4.53 13 3l1.53 1.53a3.5 3.5 0 0 1 0 4.94L13 11l-1.53-1.53a3.5 3.5 0 0 1 0-4.94Z",
            "M20 2h2v2a4 4 0 0 1-4 4h-2V6a4 4 0 0 1 4-4Z",
            "M11.47 17.47 13 19l-1.53 1.53a3.5 3.5 0 0 1-4.94 0L5 19l1.53-1.53a3.5 3.5 0 0 1 4.94 0Z",
            "M15.47 13.47 17 15l-1.53 1.53a3.5 3.5 0 0 1-4.94 0L9 15l1.53-1.53a3.5 3.5 0 0 1 4.94 0Z",
            "M19.47 9.47 21 11l-1.53 1.53a3.5 3.5 0 0 1-4.94 0L13 11l1.53-1.53a3.5 3.5 0 0 1 4.94 0Z")
    }

    val Star: ImageVector by lazy {
        stroke("Star", 2.0f,
            "M12 2.5l2.9 6 6.6.9-4.8 4.6 1.2 6.5L12 17.4 6.1 20.5l1.2-6.5L2.5 9.4l6.6-.9z")
    }

    /** Bintang penuh untuk rating (Star di atas = garis luar, dipakai sebagai bintang kosong). */
    val StarFilled: ImageVector by lazy {
        filled("StarFilled", "M12 2.5l2.9 6 6.6.9-4.8 4.6 1.2 6.5L12 17.4 6.1 20.5l1.2-6.5L2.5 9.4l6.6-.9z")
    }

    val Cookie: ImageVector by lazy {
        stroke("Cookie", 2.0f,
            "M12 2a10 10 0 1 0 10 10 4 4 0 0 1-5-5 4 4 0 0 1-5-5",
            "M8.5 8.5v.01", "M16 15.5v.01", "M12 12v.01", "M11 17v.01", "M7 14v.01")
    }

    /** Ikon judul bagian menurut kategori (cocokkan id/nama); bukan emoji. */
    fun forCategory(id: String, name: String, isBestSeller: Boolean = false): ImageVector {
        if (isBestSeller) return Flame
        val k = (id + " " + name).lowercase()
        return when {
            "serundeng" in k -> Wheat
            "ketumbar" in k -> Leaf
            "bakar" in k -> Flame
            "special" in k || "spesial" in k -> Star
            "camilan" in k -> Cookie
            else -> Menu
        }
    }


    val Minus: ImageVector by lazy { stroke("Minus", 2.6f, "M5 12h14") }

    val Check: ImageVector by lazy { stroke("Check", 2.6f, "M5 12.5l4.5 4.5L19 7.5") }

    val Equal: ImageVector by lazy { stroke("Equal", 2.4f, "M5 9h14", "M5 15h14") }

    val Trash: ImageVector by lazy {
        stroke("Trash", 2.0f,
            "M3 6h18",
            "M8 6V4a1 1 0 0 1 1-1h6a1 1 0 0 1 1 1v2",
            "M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6",
            "M10 11v6",
            "M14 11v6")
    }

    val Bag: ImageVector by lazy {
        stroke("Bag", 2.0f,
            "M6 2 3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4Z",
            "M3 6h18",
            "M16 10a4 4 0 0 1-8 0")
    }

    val Scooter: ImageVector by lazy {
        stroke("Scooter", 2.0f,
            "M2.5 17a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
            "M15.5 17a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
            "M8.5 17h7",
            "M18.5 14 16 5h-3",
            "M5.5 14V9h4")
    }

    val Qr: ImageVector by lazy {
        stroke("Qr", 2.0f,
            "M3 3h7v7H3z", "M14 3h7v7h-7z", "M3 14h7v7H3z",
            "M14 14h3v3h-3z", "M20 14v.01", "M14 20h3", "M20 17v4")
    }

    val Cash: ImageVector by lazy {
        stroke("Cash", 2.0f,
            "M3.5 6h17a1.5 1.5 0 0 1 1.5 1.5v9a1.5 1.5 0 0 1-1.5 1.5h-17A1.5 1.5 0 0 1 2 16.5v-9A1.5 1.5 0 0 1 3.5 6z",
            "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
            "M5.5 12h.01", "M18.5 12h.01")
    }

    val Camera: ImageVector by lazy {
        stroke("Camera", 2.0f,
            "M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h3.5l2-3h5l2 3H20a2 2 0 0 1 2 2z",
            "M8.5 13.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0")
    }

    val Refresh: ImageVector by lazy {
        stroke("Refresh", 2.0f,
            "M21 2v6h-6",
            "M3 12a9 9 0 0 1 15-6.7L21 8",
            "M3 22v-6h6",
            "M21 12a9 9 0 0 1-15 6.7L3 16")
    }

    val Offline: ImageVector by lazy {
        stroke("Offline", 2.0f,
            "M2.5 12a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0 -19 0",
            "M2.5 12h19",
            "M3 3l18 18")
    }

    val Plus: ImageVector by lazy {
        stroke("Plus", 2.6f, "M12 5v14M5 12h14")
    }

    val Heart: ImageVector by lazy {
        stroke("Heart", 2.0f,
            "M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z")
    }

    val Filter: ImageVector by lazy {
        stroke("Filter", 2.0f,
            "M21 4h-7", "M10 4H3", "M21 12h-9", "M8 12H3", "M21 20h-5", "M12 20H3",
            "M14 2v4", "M8 10v4", "M16 18v4")
    }

    val Crown: ImageVector by lazy {
        stroke("Crown", 2.0f,
            "M2.5 7.5 7 12l5-7 5 7 4.5-4.5L20 18H4Z",
            "M4 21.5h16")
    }

    val Megaphone: ImageVector by lazy {
        stroke("Megaphone", 2.0f,
            "m3 11 18-5v12L3 14v-3z",
            "M11.6 16.8a3 3 0 1 1-5.8-1.6")
    }

    val Home: ImageVector by lazy {
        stroke("Home", 2.0f,
            "M3 11.5 12 4l9 7.5",
            "M5 10v10h14V10",
            "M10 20v-6h4v6")
    }

    val Menu: ImageVector by lazy {
        stroke("Menu", 2.0f,
            "M3 2v7c0 1.1.9 2 2 2h4a2 2 0 0 0 2-2V2",
            "M7 2v20",
            "M21 15V2a5 5 0 0 0-5 5v6c0 1.1.9 2 2 2h3Zm0 0v7")
    }

    val Cart: ImageVector by lazy {
        stroke("Cart", 2.0f,
            "M7.8 21a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0",
            "M17.8 21a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0",
            "M2 3h3l2.6 12.4a2 2 0 0 0 2 1.6h8.6a2 2 0 0 0 2-1.5L22 7H6")
    }

    val Orders: ImageVector by lazy {
        stroke("Orders", 2.0f,
            "M9 2h6a1 1 0 0 1 1 1v2a1 1 0 0 1 -1 1h-6a1 1 0 0 1 -1 -1v-2a1 1 0 0 1 1 -1z",
            "M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2",
            "M12 11h4M12 16h4M8 11h.01M8 16h.01")
    }

    val Bell: ImageVector by lazy {
        stroke("Bell", 2.0f,
            "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9",
            "M10.3 21a1.94 1.94 0 0 0 3.4 0")
    }

    val Search: ImageVector by lazy {
        stroke("Search", 2.2f,
            "M3 11a8 8 0 1 0 16 0a8 8 0 1 0 -16 0",
            "M21 21l-4.3-4.3")
    }

    val Close: ImageVector by lazy {
        stroke("Close", 2.4f,
            "M6 6l12 12",
            "M18 6 6 18")
    }

    val Chevron: ImageVector by lazy {
        stroke("Chevron", 2.8f,
            "M9 5.5 15.5 12 9 18.5")
    }

    val Flame: ImageVector by lazy {
        stroke("Flame", 2.0f,
            "M8.5 14.5A2.5 2.5 0 0 0 11 12c0-1.38-.5-2-1-3-1.07-2.14-.22-4.05 2-6 .5 2.5 2 4.9 4 6.5 2 1.6 3 3.5 3 5.5a7 7 0 1 1-14 0c0-1.15.43-2.29 1-3a2.5 2.5 0 0 0 2.5 2.5z")
    }

    val Grid: ImageVector by lazy {
        stroke("Grid", 2.0f,
            "M4 4h6v6H4z",
            "M14 4h6v6h-6z",
            "M4 14h6v6H4z",
            "M14 14h6v6h-6z")
    }

    val Arrow: ImageVector by lazy {
        stroke("Arrow", 2.6f,
            "M5 12h14M13 6l6 6-6 6")
    }

    val ChatContact: ImageVector by lazy {
        stroke("ChatContact", 2.0f,
            "M21 12a8.5 8.5 0 0 1-12.2 7.6L3.5 21l1.5-4.9A8.5 8.5 0 1 1 21 12z",
            "M8.5 11h7M8.5 14.5h4.5")
    }

    val Phone: ImageVector by lazy {
        stroke("Phone", 2.0f,
            "M9.5 2.5h5a2.5 2.5 0 0 1 2.5 2.5v14a2.5 2.5 0 0 1 -2.5 2.5h-5a2.5 2.5 0 0 1 -2.5 -2.5v-14a2.5 2.5 0 0 1 2.5 -2.5z",
            "M11 18.5h2",
            "m10 9 1.6 1.6L14.5 7.5")
    }

    val Globe: ImageVector by lazy {
        stroke("Globe", 2.0f,
            "M2.5 12a9.5 9.5 0 1 0 19 0a9.5 9.5 0 1 0 -19 0",
            "M2.5 12h19",
            "M12 2.5c2.6 2.7 4 6 4 9.5s-1.4 6.8-4 9.5c-2.6-2.7-4-6-4-9.5s1.4-6.8 4-9.5z")
    }

    val Back: ImageVector by lazy {
        stroke("Back", 2.4f,
            "M15 6l-6 6 6 6")
    }

    val User: ImageVector by lazy {
        stroke("User", 2.0f,
            "M12 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z",
            "M20 21v-1.5a5 5 0 0 0-5-5H9a5 5 0 0 0-5 5V21")
    }

    val BookOpen: ImageVector by lazy {
        stroke("BookOpen", 2.0f,
            "M2.5 4.5H8a4 4 0 0 1 4 4V21a3 3 0 0 0-3-3H2.5z",
            "M21.5 4.5H16a4 4 0 0 0-4 4V21a3 3 0 0 1 3-3h6.5z")
    }

    val ChevronDown: ImageVector by lazy {
        stroke("ChevronDown", 2.4f, "M6 9.5l6 6 6-6")
    }

    val Send: ImageVector by lazy {
        stroke("Send", 2.0f,
            "M21.5 2.5 10.5 13.5",
            "M21.5 2.5l-7 19-4-8.5-8.5-4z")
    }

    val Lock: ImageVector by lazy {
        stroke("Lock", 2.0f,
            "M6 11h12a1.5 1.5 0 0 1 1.5 1.5v7A1.5 1.5 0 0 1 18 21H6a1.5 1.5 0 0 1-1.5-1.5v-7A1.5 1.5 0 0 1 6 11z",
            "M8 11V7.5a4 4 0 0 1 8 0V11")
    }

    val Mail: ImageVector by lazy {
        stroke("Mail", 2.0f,
            "M5.5 5h13a2.5 2.5 0 0 1 2.5 2.5v9a2.5 2.5 0 0 1 -2.5 2.5h-13a2.5 2.5 0 0 1 -2.5 -2.5v-9a2.5 2.5 0 0 1 2.5 -2.5z",
            "m3.5 7 8.5 6 8.5-6")
    }

    /** Tanda kode "</>" untuk tombol Tim Pengembang. */
    val Code: ImageVector by lazy {
        stroke("Code", 2.2f,
            "m8 7-5 5 5 5",
            "m16 7 5 5-5 5",
            "m13.5 4.5-3 15")
    }

    val Instagram: ImageVector by lazy {
        stroke("Instagram", 2.1f,
            "M8.2 3h7.6a5.2 5.2 0 0 1 5.2 5.2v7.6a5.2 5.2 0 0 1 -5.2 5.2h-7.6a5.2 5.2 0 0 1 -5.2 -5.2v-7.6a5.2 5.2 0 0 1 5.2 -5.2z",
            "M7.9 12a4.1 4.1 0 1 0 8.2 0a4.1 4.1 0 1 0 -8.2 0",
            "M17.4 6.6h.01")
    }

    val WhatsApp: ImageVector by lazy { filled("WhatsApp", "M17.5 14.4c-.3-.15-1.75-.86-2.02-.96-.27-.1-.47-.15-.67.15-.2.3-.77.96-.94 1.16-.17.2-.35.22-.65.07-.3-.15-1.26-.46-2.4-1.48-.89-.79-1.49-1.77-1.66-2.07-.17-.3-.02-.46.13-.61.13-.13.3-.35.45-.52.15-.17.2-.3.3-.5.1-.2.05-.37-.02-.52-.08-.15-.67-1.62-.92-2.22-.24-.58-.49-.5-.67-.51h-.57c-.2 0-.52.07-.8.37-.27.3-1.04 1.02-1.04 2.48s1.07 2.88 1.22 3.08c.15.2 2.1 3.2 5.08 4.49.71.31 1.26.49 1.7.63.71.23 1.36.2 1.87.12.57-.09 1.75-.72 2-1.41.25-.69.25-1.29.17-1.41-.07-.12-.27-.2-.57-.35zM12.05 21.8h-.01a9.9 9.9 0 0 1-5.03-1.38l-.36-.21-3.74.98 1-3.65-.24-.37a9.86 9.86 0 0 1-1.51-5.26c0-5.45 4.44-9.88 9.89-9.88 2.64 0 5.12 1.03 6.99 2.9a9.82 9.82 0 0 1 2.89 6.99c0 5.45-4.44 9.88-9.88 9.88zM20.52 3.45A11.8 11.8 0 0 0 12.05 0C5.5 0 .16 5.34.16 11.89c0 2.1.55 4.14 1.59 5.95L.06 24l6.3-1.65a11.88 11.88 0 0 0 5.68 1.45h.01c6.55 0 11.89-5.34 11.89-11.89 0-3.18-1.24-6.16-3.48-8.4z") }

    val TikTok: ImageVector by lazy { filled("TikTok", "M12.525.02c1.31-.02 2.61-.01 3.91-.02.08 1.53.63 3.09 1.75 4.17 1.12 1.11 2.7 1.62 4.24 1.79v4.03c-1.44-.05-2.89-.35-4.2-.97-.57-.26-1.1-.59-1.62-.93-.01 2.92.01 5.84-.02 8.75-.08 1.4-.54 2.79-1.35 3.94-1.31 1.92-3.58 3.17-5.91 3.21-1.43.08-2.86-.31-4.08-1.03-2.02-1.19-3.44-3.37-3.65-5.71-.02-.5-.03-1-.01-1.49.18-1.9 1.12-3.72 2.58-4.96 1.66-1.44 3.98-2.13 6.15-1.72.02 1.48-.04 2.96-.04 4.44-.99-.32-2.15-.23-3.02.37-.63.41-1.11 1.04-1.36 1.75-.21.51-.15 1.07-.14 1.61.24 1.64 1.82 3.02 3.5 2.87 1.12-.01 2.19-.66 2.77-1.61.19-.33.4-.67.41-1.06.1-1.79.06-3.57.07-5.36.01-4.03-.01-8.05.02-12.07z") }

    // --- Halaman Tim Pengembang ---
    val Bug: ImageVector by lazy {
        stroke("Bug", 2.0f,
            "m8 2 1.88 1.88", "M14.12 3.88 16 2", "M9 7.13v-1a3 3 0 1 1 6 0v1",
            "M12 20c-3.3 0-6-2.7-6-6v-3a4 4 0 0 1 4-4h4a4 4 0 0 1 4 4v3c0 3.3-2.7 6-6 6",
            "M12 20v-9", "M6.53 9C4.6 8.8 3 7.1 3 5", "M6 13H2", "M3 21c0-2.1 1.7-3.9 3.8-4",
            "M20.97 5c0 2.1-1.6 3.8-3.5 4", "M22 13h-4", "M17.2 17c2.1.1 3.8 1.9 3.8 4")
    }

    val Palette: ImageVector by lazy {
        stroke("Palette", 2.0f,
            "M12 22a1 1 0 0 1 0-20 10 9 0 0 1 10 9 5 5 0 0 1-5 5h-2.25a1.75 1.75 0 0 0-1.4 2.8l.3.4a1.75 1.75 0 0 1-1.4 2.8z",
            "M13.5 6.5h.01", "M17.5 10.5h.01", "M6.5 12.5h.01", "M8.5 7.5h.01")
    }

    val People: ImageVector by lazy {
        stroke("People", 2.0f,
            "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2", "M9 3a4 4 0 1 0 0 8 4 4 0 0 0 0-8z",
            "M22 21v-2a4 4 0 0 0-3-3.87", "M16 3.13a4 4 0 0 1 0 7.75")
    }

    val Info: ImageVector by lazy {
        stroke("Info", 2.2f, "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20z", "M12 16v-4", "M12 8h.01")
    }

    val Android: ImageVector by lazy {
        filled("Android", "M17.6 9.48l1.84-3.18c.16-.31.04-.69-.26-.85a.637.637 0 0 0-.83.22l-1.88 3.24a11.463 11.463 0 0 0-8.94 0L5.65 5.67a.643.643 0 0 0-.87-.2c-.28.18-.37.54-.22.83L6.4 9.48A10.78 10.78 0 0 0 1 18h22a10.78 10.78 0 0 0-5.4-8.52zM7 15.25a1.25 1.25 0 1 1 0-2.5 1.25 1.25 0 0 1 0 2.5zm10 0a1.25 1.25 0 1 1 0-2.5 1.25 1.25 0 0 1 0 2.5z")
    }

    val Sparkle: ImageVector by lazy {
        filled("Sparkle", "M12 3c.5 4.6 2.4 6.5 9 9-6.6 2.5-8.5 4.4-9 9-.5-4.6-2.4-6.5-9-9 6.6-2.5 8.5-4.4 9-9z")
    }
}
