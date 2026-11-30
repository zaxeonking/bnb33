package com.bnbcemilan.app.ui.nav

/** Empat tab utama, urutan sama dengan TAB_ORDER di web. */
enum class AppTab(val label: String) {
    HOME("BERANDA"),
    MENU("MENU"),
    CART("KERANJANG"),
    ORDERS("PESANAN");

    companion object {
        /** Nama tersimpan -> tab; nilai tak dikenal jatuh ke Beranda. */
        fun fromName(name: String?): AppTab = entries.firstOrNull { it.name == name } ?: HOME
    }
}

/** Aturan tombol Kembali (predictive back): dari tab lain kembali ke Beranda dulu, baru keluar. */
object NavRules {
    fun interceptsBack(current: AppTab): Boolean = current != AppTab.HOME
    fun backTarget(current: AppTab): AppTab = AppTab.HOME

    /** Arah transisi: +1 bila tujuan di kanan tab asal, -1 di kiri, 0 bila sama. */
    fun direction(from: AppTab, to: AppTab): Int = when {
        to.ordinal > from.ordinal -> 1
        to.ordinal < from.ordinal -> -1
        else -> 0
    }
}
