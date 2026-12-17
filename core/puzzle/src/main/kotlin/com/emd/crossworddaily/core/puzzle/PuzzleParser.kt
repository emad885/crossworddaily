package com.emd.crossworddaily.core.puzzle

import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlinx.serialization.json.Json

/** Thrown when a puzzle file is malformed or internally inconsistent. */
class PuzzleFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Turns puzzle JSON into a [Puzzle], checking that the file is structurally sound:
 * a rectangular grid of valid characters, every white square inside an answer, and
 * exactly one matching clue per answer.
 *
 * Puzzle *quality* rules (minimum word length, symmetry, connectivity, repeated
 * answers…) are a separate validator, so the app can still open a puzzle that is
 * well-formed but stylistically imperfect.
 */
object PuzzleParser {
    /** The newest schema this app version understands. */
    const val CURRENT_SCHEMA_VERSION = 1

    // ignoreUnknownKeys: newer files may add optional fields; older apps simply skip them.
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): Puzzle {
        val file = try {
            json.decodeFromString<PuzzleFile>(text)
        } catch (e: IllegalArgumentException) { // includes kotlinx SerializationException
            throw PuzzleFormatException("Not a valid puzzle file: ${e.message}", e)
        }
        return toPuzzle(file)
    }

    private fun toPuzzle(file: PuzzleFile): Puzzle {
        val name = "Puzzle '${file.id}'"
        if (file.schemaVersion !in 1..CURRENT_SCHEMA_VERSION) {
            fail("$name uses schema version ${file.schemaVersion}; this app supports up to $CURRENT_SCHEMA_VERSION")
        }

        val rows = file.grid
        if (rows.isEmpty() || rows.first().isEmpty()) fail("$name has an empty grid")
        val width = rows.first().length
        rows.forEachIndexed { index, row ->
            if (row.length != width) fail("$name: grid row $index has ${row.length} squares, expected $width")
            row.forEach { ch ->
                if (ch != BLOCK_CHAR && ch !in 'A'..'Z') {
                    fail("$name: grid row $index contains '$ch'; only A–Z and '$BLOCK_CHAR' are allowed")
                }
            }
        }

        val date = file.date?.let {
            try {
                LocalDate.parse(it)
            } catch (e: DateTimeParseException) {
                throw PuzzleFormatException("$name has an invalid date '$it'", e)
            }
        }

        val slots = findSlots(rows)
        if (slots.isEmpty()) fail("$name has no answers")
        val slotCells = slots.flatMap { it.cells }.toSet()
        rows.forEachIndexed { r, row ->
            row.forEachIndexed { c, ch ->
                if (ch != BLOCK_CHAR && Position(r, c) !in slotCells) {
                    fail("$name: the square at row $r, column $c is not part of any answer")
                }
            }
        }
        val entries = file.clues.groupBy { it.number to it.direction }
        entries.forEach { (key, list) ->
            if (list.size > 1) fail("$name has ${list.size} clues for ${key.first} ${key.second}")
        }
        val slotKeys = slots.map { it.number to it.direction }.toSet()
        entries.keys.firstOrNull { it !in slotKeys }?.let { (number, direction) ->
            fail("$name has a clue for $number $direction, but no answer starts there in the grid")
        }

        val clues = slots.map { slot ->
            val entry = entries[slot.number to slot.direction]?.single()
                ?: fail("$name is missing a clue for ${slot.number} ${slot.direction}")
            val gridAnswer = slot.cells.joinToString("") { rows[it.row][it.col].toString() }
            if (entry.answer.uppercase() != gridAnswer) {
                fail("$name: ${slot.number} ${slot.direction} answer is '${entry.answer}' but the grid spells '$gridAnswer'")
            }
            if (entry.clue.isBlank()) fail("$name: ${slot.number} ${slot.direction} has no clue text")
            if (entry.explanation.isBlank()) fail("$name: ${slot.number} ${slot.direction} has no explanation")
            Clue(slot.number, slot.direction, entry.clue.trim(), gridAnswer, entry.explanation.trim(), slot.cells)
        }.sortedWith(compareBy({ it.direction }, { it.number }))

        val numberAt = slots.associate { it.cells.first() to it.number }
        val cells = rows.flatMapIndexed { r, row ->
            row.mapIndexed { c, ch ->
                if (ch == BLOCK_CHAR) Cell.Block else Cell.Letter(ch, numberAt[Position(r, c)])
            }
        }

        return Puzzle(
            id = file.id,
            title = file.title,
            date = date,
            difficulty = file.difficulty,
            category = file.category,
            author = file.author,
            grid = Grid(width, rows.size, cells),
            clues = clues,
        )
    }

    private fun fail(message: String): Nothing = throw PuzzleFormatException(message)
}
