package com.bnbcemilan.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf

/**
 * Penanda "tab ini baru ditinggalkan". AppRoot menaikkan angkanya tiap kali pengguna meninggalkan sebuah tab;
 * tiap layar memakai [ResetOnTabLeave] untuk mengembalikan posisi gulirnya ke awal.
 */
val LocalTabReset = compositionLocalOf { 0 }

/** Menjalankan [block] (mis. scroll ke atas) setiap kali tab ini ditinggalkan. Tidak jalan di tampilan pertama. */
@Composable
fun ResetOnTabLeave(block: suspend () -> Unit) {
    val token = LocalTabReset.current
    LaunchedEffect(token) { if (token > 0) block() }
}
