package com.bnbcemilan.app.core

/** Sapaan berdasar jam lokal perangkat (sama dengan initGreeting() di web: <11 pagi, <15 siang, <18 sore, selain itu malam). */
object Greeting {
    fun part(hour: Int): String = when {
        hour < 11 -> "pagi"
        hour < 15 -> "siang"
        hour < 18 -> "sore"
        else -> "malam"
    }

    fun text(hour: Int): String = "Selamat ${part(hour)}, Sobat Cemilan! \uD83D\uDC4B"
}
