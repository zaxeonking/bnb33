package com.bnbcemilan.app.core

/** Konfigurasi toko & batas-batas yang sama dengan web v16 (js/data.js, js/live.js, api/orders.js). */
object StoreConfig {
    const val NAME = "BnB Cemilan"
    const val TAGLINE = "JAJANAN FAVORIT"

    /** Nomor WhatsApp penerima pesanan: format internasional tanpa "+" atau spasi. */
    const val WHATSAPP_NUMBER = "6287722011556"

    const val MAX_ORDERS = 20
    const val MAX_NOTIFS = 50
    const val POLL_MS = 30_000L
    const val ACTIVE_MS = 2L * 24 * 3600 * 1000

    /** Batas server (api/orders.js): maks 50 baris, qty 1..99 per baris. */
    const val MAX_LINES = 50
    const val MAX_QTY = 99
}
