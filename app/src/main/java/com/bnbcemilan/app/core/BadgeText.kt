package com.bnbcemilan.app.core

/** Teks badge angka (keranjang, lonceng): disembunyikan bila 0, "99+" bila lebih dari 99 (sama dengan web). */
object BadgeText {
    fun of(count: Int): String? = when {
        count <= 0 -> null
        count > 99 -> "99+"
        else -> count.toString()
    }
}
