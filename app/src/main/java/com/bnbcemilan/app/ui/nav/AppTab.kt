package com.bnbcemilan.app.ui.nav

/** Lima tab utama. Keranjang di tengah (tombol besar menonjol); Profil menyusul halamannya nanti. */
enum class AppTab(val label: String) {
    HOME("BERANDA"),
    MENU("MENU"),
    CART("KERANJANG"),
    ORDERS("PESANAN"),
    PROFILE("PROFIL");

    companion object {
        /** Nama tersimpan -> tab; nilai tak dikenal jatuh ke Beranda. */
        fun fromName(name: String?): AppTab = entries.firstOrNull { it.name == name } ?: HOME
    }
}

/**
 * Aturan tombol Kembali: kembali ke tab yang terakhir dibuka sebelumnya ([history], yang terbaru di
 * belakang). Bila riwayat kosong, dari tab lain kembali ke Beranda, dan dari Beranda baru keluar aplikasi.
 */
object NavRules {
    private const val MAX_HISTORY = 8

    fun interceptsBack(current: AppTab, history: List<AppTab> = emptyList()): Boolean =
        history.isNotEmpty() || current != AppTab.HOME

    fun backTarget(current: AppTab, history: List<AppTab> = emptyList()): AppTab =
        history.lastOrNull() ?: AppTab.HOME

    /** Riwayat setelah pindah dari [from] ke [to]: tab asal dicatat sebagai yang terbaru, tanpa duplikat. */
    fun pushed(history: List<AppTab>, from: AppTab, to: AppTab): List<AppTab> {
        if (from == to) return history
        return (history.filter { it != from && it != to } + from).takeLast(MAX_HISTORY)
    }

    /** Riwayat setelah menekan Kembali (tab teratas dipakai). */
    fun popped(history: List<AppTab>): List<AppTab> = history.dropLast(1)

    fun encode(history: List<AppTab>): String = history.joinToString(",") { it.name }
    fun decode(text: String): List<AppTab> =
        if (text.isEmpty()) emptyList() else text.split(",").map { AppTab.fromName(it) }

    /** Arah transisi: +1 bila tujuan di kanan tab asal, -1 di kiri, 0 bila sama. */
    fun direction(from: AppTab, to: AppTab): Int = when {
        to.ordinal > from.ordinal -> 1
        to.ordinal < from.ordinal -> -1
        else -> 0
    }
}
