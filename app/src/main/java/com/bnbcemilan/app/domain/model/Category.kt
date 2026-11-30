package com.bnbcemilan.app.domain.model

data class Category(
    val id: String,
    val name: String,
    val emoji: String = "",
    val color: String = "",
    val sortOrder: Int? = null,
) {
    companion object {
        /** Kategori cadangan bila server tidak mengirim kategori (js/data.js). */
        val FALLBACK: List<Category> = listOf(
            Category("serundeng", "Serundeng", "🍚", "#556B2F"),
            Category("ketumbar", "Bumbu Ketumbar", "🌿", "#8B5E3C"),
            Category("bakar", "Bakar-bakaran", "🔥", "#D97706"),
            Category("special", "Special", "🍛", "#556B2F"),
            Category("camilan", "Camilan", "🍟", "#D97706"),
        )
    }
}
