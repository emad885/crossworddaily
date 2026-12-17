package com.emd.crossworddaily.core.puzzle.fill

/**
 * True when two answers are too alike to share a grid: they have the same [stemOf]
 * (RISK/RISKS), or one contains the other and the shorter has 4+ letters
 * (FRESCO/ALFRESCO, ERASE/ERASER). Short words are allowed inside longer ones, since
 * TEA in STEAM is normal.
 */
fun tooSimilar(a: String, b: String): Boolean {
    if (stemOf(a) == stemOf(b)) return true
    val (shorter, longer) = if (a.length <= b.length) a to b else b to a
    return shorter.length >= 4 && shorter in longer
}

/**
 * A rough word stem, used to stop one grid containing two forms of the same word
 * (RISK and RISKS, EAT and EATEN). It strips one common English ending, keeping at least
 * three letters. Irregular forms (EAT/ATE) are not caught; reviewers can spot those.
 */
fun stemOf(word: String): String {
    for ((suffix, replacement) in SUFFIXES) {
        if (word.endsWith(suffix) && word.length - suffix.length + replacement.length >= 3) {
            return word.dropLast(suffix.length) + replacement
        }
    }
    return word
}

// Longest endings first so "IES" wins over "S".
private val SUFFIXES = listOf(
    "IES" to "Y", "INGS" to "", "ING" to "", "EST" to "", "ERS" to "", "ER" to "",
    "EN" to "", "ED" to "", "ES" to "", "LY" to "", "S" to "",
)
