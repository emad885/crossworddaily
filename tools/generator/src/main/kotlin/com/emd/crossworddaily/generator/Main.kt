package com.emd.crossworddaily.generator

import com.emd.crossworddaily.core.puzzle.fill.WordList
import com.emd.crossworddaily.core.puzzle.Difficulty
import com.emd.crossworddaily.core.puzzle.PuzzleFile
import com.emd.crossworddaily.core.puzzle.PuzzleParser
import com.emd.crossworddaily.core.puzzle.PuzzleValidator
import com.emd.crossworddaily.core.puzzle.findSlots
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.system.exitProcess

private const val USAGE = """
Crossword Daily puzzle generator. Run from the repository root:
  ./gradlew :tools:generator:run --args="<command> [options]"

Commands:
  fill      --difficulty EASY|MEDIUM|HARD --start YYYY-MM-DD [--days 1] [--seed N] [--force]
            [--clued-bonus 12]
            Generate filled grids (answers only) into content/drafts/.
            The seed defaults to one derived from date + difficulty, so re-running is repeatable.
            Words that already have a clue, or appear in another draft, get --clued-bonus extra
            score: higher means more reuse and fewer new clues to write.
  category --name ID --difficulty EASY|MEDIUM|HARD [--count 3] [--min-theme N] [--force]
            Generate themed drafts from content/themes/ID.txt (one word per line): theme words
            are strongly preferred, and a grid needs at least --min-theme of them
            (default: 2 Easy, 4 Medium, 6 Hard). Ids are ID-difficulty-N.
  needed    List answers in the drafts that have no clue in the clue bank yet,
            and write them to content/clues/needed.txt.
  assemble  [--allow-unreviewed]
            Add clues from content/clues/bank.jsonl to each draft. Complete, valid puzzles go
            to content/puzzles/, with a Markdown review sheet in content/review/. Daily
            puzzles dated today or earlier that already exist are left untouched.
  validate  Check every puzzle in content/puzzles/ against the parser and quality rules.
  publish   [--out build/feed]
            Write the remote feed: manifest.json plus puzzles/<id>.json, ready to upload to
            the static host set as crossword.feedUrl. Only valid puzzles are published.
"""

private val DRAFTS = File("content/drafts")
private val PUZZLES = File("content/puzzles")
private val REVIEW = File("content/review")
private val BANK = File("content/clues/bank.jsonl")
private val NEEDED = File("content/clues/needed.txt")
private val DATA = File("tools/generator/data")

/**
 * Words never used: the public list, our own additions, and every word in the word list
 * that contains one of the roots in blocked-substrings.txt (catches variant spellings).
 */
private val blockedWords by lazy {
    val exact = WordList.readWordSet(File(DATA, "blocked.txt"), File(DATA, "blocked-extra.txt"))
    val roots = WordList.readWordSet(File(DATA, "blocked-substrings.txt"))
    val containing = File(DATA, "words.txt").useLines { lines ->
        lines.map { it.substringBefore(';').trim().uppercase() }
            .filter { word -> roots.any { it in word } }
            .toSet()
    }
    exact + containing
}
private val validator by lazy { PuzzleValidator(blockedWords = blockedWords) }

fun main(args: Array<String>) {
    val command = args.firstOrNull() ?: fail(USAGE)
    val options = parseOptions(args.drop(1))
    when (command) {
        "fill" -> fill(options)
        "category" -> category(options)
        "needed" -> needed()
        "assemble" -> assemble(allowUnreviewed = "allow-unreviewed" in options)
        "validate" -> validate()
        "publish" -> publish(File(options["out"] ?: "build/feed"))
        else -> fail("Unknown command '$command'.\n$USAGE")
    }
}

private fun fill(options: Map<String, String>) {
    val difficulty = Difficulty.valueOf(options["difficulty"]?.uppercase() ?: fail("--difficulty is required"))
    val start = LocalDate.parse(options["start"] ?: fail("--start is required"))
    val days = options["days"]?.toInt() ?: 1
    val force = "force" in options

    val words = WordList.load(File(DATA, "words.txt"), blockedWords)
    val generator = PuzzleGenerator(words)
    val cluedBonus = options["clued-bonus"]?.toInt() ?: CLUED_BONUS
    // Words with a clue already, or in another draft (so they'll need a clue only once).
    val known = (ClueBank.load(BANK).answers + drafts().flatMap { d -> d.clues.map { it.answer } }).toMutableSet()
    DRAFTS.mkdirs()

    for (day in 0 until days) {
        val date = start.plusDays(day.toLong())
        val id = "daily-$date-${difficulty.name.lowercase()}"
        val out = File(DRAFTS, "$id.json")
        if (out.exists() && !force) {
            println("skip  $id (draft exists; use --force to replace)")
            continue
        }
        val seed = options["seed"]?.toLong()?.plus(day) ?: (date.toEpochDay() * 3 + difficulty.ordinal)
        val started = System.currentTimeMillis()
        // Known words get a boost, so less new clue writing is needed.
        val rows = generator.generateGrid(difficulty, seed, bonus = { if (it in known) cluedBonus else 0 })
        if (rows == null) {
            println("Could not fill a $difficulty grid for $date (seed $seed); skipped")
            continue
        }
        val title = "${difficulty.label()} · ${date.format(TITLE_DATE)}"
        out.writeText(Assembler.json.encodeToString(generator.draft(id, title, date.toString(), difficulty, rows)) + "\n")
        known += findSlots(rows).map { slot -> slot.cells.joinToString("") { rows[it.row][it.col].toString() } }
        println("fill  $id in ${System.currentTimeMillis() - started} ms")
        rows.forEach { println("        $it") }
    }
}

private const val CLUED_BONUS = 12
private const val THEME_BONUS = 60

private fun category(options: Map<String, String>) {
    val name = options["name"] ?: fail("--name is required")
    val difficulty = Difficulty.valueOf(options["difficulty"]?.uppercase() ?: fail("--difficulty is required"))
    val count = options["count"]?.toInt() ?: 3
    val minTheme = options["min-theme"]?.toInt() ?: when (difficulty) {
        Difficulty.EASY -> 2
        Difficulty.MEDIUM -> 4
        Difficulty.HARD -> 6
    }
    val themeFile = File("content/themes/$name.txt")
    if (!themeFile.exists()) fail("No theme word list at $themeFile")
    val theme = themeFile.readLines().map { it.trim().uppercase() }.filter { it.matches(Regex("[A-Z]{3,15}")) }.toSet()

    val words = WordList.load(File(DATA, "words.txt"), blockedWords)
    // Theme words missing from the main list are added with a middling score, so they can be used.
    val missing = theme.filterNot { words.contains(it) || it in blockedWords }
    val all = if (missing.isEmpty()) words else WordList.load(File(DATA, "words.txt"), blockedWords, extra = missing.associateWith { 50 })
    val generator = PuzzleGenerator(all)
    val clued = ClueBank.load(BANK).answers
    DRAFTS.mkdirs()
    // Theme words already used by this pack's other puzzles don't get the bonus or count
    // towards --min-theme, so each puzzle in a pack brings new theme words.
    val usedTheme = drafts().filter { it.category == name }
        .flatMap { draft -> draft.clues.map { it.answer } }
        .filter { it in theme }
        .toMutableSet()

    for (n in 1..count) {
        val id = "$name-${difficulty.name.lowercase()}-$n"
        val out = File(DRAFTS, "$id.json")
        if (out.exists() && "force" !in options) {
            println("skip  $id (draft exists; use --force to replace)")
            continue
        }
        if (out.exists()) {
            // Being replaced: its words are free for reuse.
            Assembler.json.decodeFromString<PuzzleFile>(out.readText()).clues.forEach { usedTheme -= it.answer }
        }
        val seed = options["seed"]?.toLong()?.plus(n) ?: (name.hashCode().toLong() * 31 + difficulty.ordinal * 7 + n)
        val started = System.currentTimeMillis()
        val rows = generator.generateGrid(
            difficulty,
            seed,
            maxAttempts = 2_000,
            bonus = { if (it in theme && it !in usedTheme) THEME_BONUS else if (it in clued) CLUED_BONUS else 0 },
            accept = { grid -> findSlots(grid).count { slot -> slot.answer(grid).let { it in theme && it !in usedTheme } } >= minTheme },
        ) ?: fail("Could not fill a themed $difficulty grid for $name (seed $seed)")
        val themeWords = findSlots(rows).map { it.answer(rows) }.filter { it in theme }
        usedTheme += themeWords
        val title = "${name.replaceFirstChar { it.uppercase() }} · ${difficulty.label()} $n"
        out.writeText(Assembler.json.encodeToString(generator.draft(id, title, null, difficulty, rows, category = name)) + "\n")
        println("fill  $id in ${System.currentTimeMillis() - started} ms, theme words: ${themeWords.joinToString()}")
        rows.forEach { println("        $it") }
    }
}

private fun com.emd.crossworddaily.core.puzzle.Slot.answer(rows: List<String>): String =
    cells.joinToString("") { rows[it.row][it.col].toString() }

private fun needed() {
    val bank = ClueBank.load(BANK)
    val missing = drafts().flatMap { draft ->
        draft.clues.filter { bank.pick(it.answer, draft.difficulty, allowUnreviewed = true, category = draft.category) == null }
            .map { draft.difficulty to it.answer }
    }.distinct().sortedWith(compareBy({ it.first }, { it.second }))

    NEEDED.parentFile.mkdirs()
    NEEDED.writeText(missing.joinToString("") { (difficulty, answer) -> "$difficulty $answer\n" })
    println("${missing.size} answers need clues; list written to $NEEDED")
}

private fun assemble(allowUnreviewed: Boolean) {
    val assembler = Assembler(ClueBank.load(BANK), validator)
    PUZZLES.mkdirs()
    REVIEW.mkdirs()
    var ready = 0
    var kept = 0
    val today = LocalDate.now()
    for (draft in drafts()) {
        // A daily that has already been released is never rewritten (players may have it
        // half-solved or remember its clues), even if the clue bank has changed since.
        val released = draft.date?.let { LocalDate.parse(it) }?.let { !it.isAfter(today) } == true
        if (released && File(PUZZLES, "${draft.id}.json").exists()) {
            kept++
            continue
        }
        when (val result = assembler.assemble(draft, allowUnreviewed)) {
            is Assembler.Result.Ready -> {
                File(PUZZLES, "${draft.id}.json").writeText(Assembler.json.encodeToString(result.file) + "\n")
                File(REVIEW, "${draft.id}.md").writeText(ReviewSheet.render(result.puzzle))
                println("ready    ${draft.id}")
                ready++
            }
            is Assembler.Result.MissingClues ->
                println("missing  ${draft.id}: no ${if (allowUnreviewed) "" else "reviewed "}clue for ${result.answers.joinToString()}")
            is Assembler.Result.Invalid ->
                println("INVALID  ${draft.id}:\n" + result.problems.joinToString("\n") { "           - $it" })
        }
    }
    println("$ready puzzle(s) written to $PUZZLES; $kept released daily puzzle(s) left as they are")
}

private fun validate() {
    val files = PUZZLES.listFiles { f -> f.extension == "json" }.orEmpty().sortedBy { it.name }
    var failures = 0
    for (file in files) {
        val problems = try {
            val puzzle = PuzzleParser.parse(file.readText())
            buildList {
                if ("${puzzle.id}.json" != file.name) add("file name does not match id '${puzzle.id}'")
                addAll(validator.validate(puzzle).map { it.message })
            }
        } catch (e: Exception) {
            listOf(e.message ?: e.toString())
        }
        if (problems.isEmpty()) {
            println("ok       ${file.name}")
        } else {
            failures++
            println("INVALID  ${file.name}\n" + problems.joinToString("\n") { "           - $it" })
        }
    }
    println("${files.size - failures}/${files.size} puzzles valid")
    if (failures > 0) exitProcess(1)
}

private fun publish(out: File) {
    val files = PUZZLES.listFiles { f -> f.extension == "json" }.orEmpty().sortedBy { it.name }
    val puzzleDir = File(out, "puzzles").apply { deleteRecursively(); mkdirs() }
    val entries = files.mapNotNull { file ->
        val text = file.readText()
        val puzzle = try {
            PuzzleParser.parse(text).takeIf { validator.validate(it).isEmpty() && "${it.id}.json" == file.name }
        } catch (e: Exception) {
            null
        }
        if (puzzle == null) {
            println("skipped  ${file.name} (run validate for details)")
            return@mapNotNull null
        }
        File(puzzleDir, file.name).writeText(text)
        FeedEntryOut(puzzle.id, "puzzles/${file.name}", sha256(text))
    }
    File(out, "manifest.json").writeText(Assembler.json.encodeToString(FeedManifestOut(version = 1, puzzles = entries)) + "\n")
    println("${entries.size} puzzle(s) published to $out")
}

/** Same shape as FeedManifest in core:data (the app's side of the format). */
@kotlinx.serialization.Serializable
private data class FeedManifestOut(val version: Int, val puzzles: List<FeedEntryOut>)

@kotlinx.serialization.Serializable
private data class FeedEntryOut(val id: String, val path: String, val sha256: String)

private fun sha256(text: String): String =
    java.security.MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

private fun drafts(): List<PuzzleFile> = DRAFTS.listFiles { f -> f.extension == "json" }.orEmpty()
    .sortedBy { it.name }
    .map { Assembler.json.decodeFromString<PuzzleFile>(it.readText()) }

private val TITLE_DATE = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.UK)

private fun Difficulty.label() = name.lowercase().replaceFirstChar { it.uppercase() }

/** Parses `--name value` pairs; a flag with no value (e.g. `--force`) maps to "true". */
private fun parseOptions(args: List<String>): Map<String, String> {
    val options = mutableMapOf<String, String>()
    var i = 0
    while (i < args.size) {
        val name = args[i].removePrefix("--").takeIf { args[i].startsWith("--") } ?: fail("Unexpected argument '${args[i]}'")
        val value = args.getOrNull(i + 1)?.takeUnless { it.startsWith("--") }
        options[name] = value ?: "true"
        i += if (value == null) 1 else 2
    }
    return options
}

private fun fail(message: String): Nothing {
    System.err.println(message.trim())
    exitProcess(1)
}
