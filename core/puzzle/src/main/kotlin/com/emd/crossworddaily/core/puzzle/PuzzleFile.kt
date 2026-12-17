package com.emd.crossworddaily.core.puzzle

import kotlinx.serialization.Serializable

/*
 * The puzzle JSON format, schema version 1. See docs/puzzle-format.md.
 *
 * These classes mirror the file exactly and are internal: the rest of the app only
 * sees the Puzzle model. Adding an optional field is backwards compatible (old apps
 * ignore it). Any breaking change must increase schemaVersion.
 */

@Serializable
internal data class PuzzleFile(
    val schemaVersion: Int,
    val id: String,
    val title: String,
    /** ISO date, e.g. "2026-12-17", for daily puzzles. */
    val date: String? = null,
    val difficulty: Difficulty,
    val category: String? = null,
    val author: String,
    /** One string per row: letters A–Z for answers, '#' for black squares. */
    val grid: List<String>,
    val clues: List<ClueEntry>,
)

@Serializable
internal data class ClueEntry(
    val number: Int,
    val direction: Direction,
    /** Must match the letters in the grid; stored too so reviewers can read clues alongside answers. */
    val answer: String,
    val clue: String,
    val explanation: String,
)
