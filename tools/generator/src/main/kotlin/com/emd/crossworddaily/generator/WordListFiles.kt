package com.emd.crossworddaily.generator

import com.emd.crossworddaily.core.puzzle.fill.WordList
import java.io.File

/** Reads `WORD;score` lines from [file]; [extra] adds words (with scores) that aren't in it, e.g. theme words. */
fun WordList.Companion.load(file: File, blocked: Set<String>, extra: Map<String, Int> = emptyMap()): WordList =
    file.useLines { parse(it, blocked, extra) }

/** Reads one-word-per-line lists such as blocked.txt, uppercased. */
fun WordList.Companion.readWordSet(vararg files: File): Set<String> = files
    .filter { it.exists() }
    .flatMap { it.readLines() }
    .map { it.trim().uppercase() }
    .filter { it.isNotEmpty() && !it.startsWith("#") }
    .toSet()
