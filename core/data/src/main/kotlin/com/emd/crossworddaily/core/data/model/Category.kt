package com.emd.crossworddaily.core.data.model

/**
 * Themed puzzle packs. The id matches the puzzle file's "category" field. Unknown ids
 * (e.g. a pack added on the server before the app knows it) still work with a generic look.
 */
data class Category(val id: String, val title: String, val emoji: String, val description: String) {
    companion object {
        val KNOWN = listOf(
            Category("animals", "Animals", "🦊", "Creatures great and small"),
            Category("food", "Food & Drink", "🍋", "From the kitchen and the market"),
            Category("science", "Science", "🔬", "Atoms, planets and everything between"),
            Category("geography", "Geography", "🌍", "Places, landscapes and the natural world"),
            Category("sports", "Sports & Games", "⚽", "On the pitch and round the table"),
            Category("music", "Music & Arts", "🎵", "Instruments, art and performance"),
        )

        fun forId(id: String): Category = KNOWN.firstOrNull { it.id == id }
            ?: Category(id, id.replaceFirstChar { it.uppercase() }, "🧩", "Themed puzzles")
    }
}
