package com.emd.crossworddaily.core.ui.component

/** "0:07", "4:05", "1:02:03". */
fun formatElapsed(millis: Long): String {
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}

/** Spoiler-free text for sharing a solve. */
fun shareText(title: String, elapsedMillis: Long, hintsUsed: Int): String = buildString {
    append("Crossword Daily: I solved \"$title\" in ${formatElapsed(elapsedMillis)}")
    append(if (hintsUsed == 0) " with no hints! 🧩" else " using $hintsUsed hint${if (hintsUsed == 1) "" else "s"} 🧩")
}
